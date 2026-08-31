import os
import time
from document_processor import DocumentProcessor
import redis
import json
import hashlib

class QAEngine:
    MAX_HISTORY_ROUNDS = 6      # 完整保留的最近轮数（1轮 = 一问一答）
    MAX_HISTORY_CHARS = 3000    # 历史上下文总字符预算
    MAX_SOURCE_CHARS = 500      # 单个引用片段最大字符数
    
    def __init__(self):
        self.document_processor = DocumentProcessor()
        try:
            redis_host = os.environ.get("REDIS_HOST", "localhost")
            self.redis_client = redis.Redis(host=redis_host, port=6379, db=0, socket_connect_timeout=2)
            self.redis_client.ping()
        except:
            print("Redis not available, caching disabled")
            self.redis_client = None
        self.cache_ttl = 86400
        self._llm_ready = False
        self.last_stream_sources = []
        self._init_llm()
    
    def _init_llm(self):
        self.api_key = os.environ.get("OPENAI_API_KEY")
        self.base_url = os.environ.get("OPENAI_BASE_URL", "https://api.openai.com/v1")
        self.model = os.environ.get("LLM_MODEL", "gpt-3.5-turbo")
        if self.api_key and self.api_key != "sk-your-key-here":
            self._llm_ready = True
            print(f"LLM ready: {self.model} via {self.base_url}")
        else:
            print("No API key configured, using search-only mode")
    
    def _call_deepseek(self, prompt):
        try:
            import requests
            headers = {
                "Authorization": f"Bearer {self.api_key}",
                "Content-Type": "application/json"
            }
            data = {
                "model": self.model,
                "messages": [{"role": "user", "content": prompt}],
                "temperature": 0,
                "max_tokens": 1024
            }
            resp = requests.post(
                f"{self.base_url}/chat/completions",
                headers=headers,
                json=data,
                timeout=60,
                proxies={"http": None, "https": None}  # bypass system proxy
            )
            if resp.status_code == 200:
                return resp.json()["choices"][0]["message"]["content"].strip()
            else:
                print(f"LLM API error {resp.status_code}: {resp.text[:200]}")
                return None
        except Exception as e:
            print(f"LLM call failed: {e}")
            return None
    
    def _summarize_history(self, messages):
        """使用 LLM 将早期对话压缩为摘要，避免长对话丢失上下文"""
        try:
            transcript = "\n".join([
                f"{'用户' if m.get('role') == 'user' else '助手'}: {str(m.get('content', ''))[:300]}"
                for m in messages
            ])
            if not transcript.strip():
                return ""
            prompt = (f"请将以下对话压缩为不超过100字的中文摘要，保留关键信息和上下文，"
                      f"以便后续对话能理解之前聊过的内容。\n\n对话内容：\n{transcript}\n\n摘要：")
            summary = self._call_deepseek(prompt)
            return summary[:200] if summary else ""
        except Exception as e:
            print(f"Summarize history failed: {e}")
            return ""
    
    def _build_history_text(self, history):
        """构建对话历史文本：滑动窗口保留最近 N 轮，更早的历史压缩为摘要，并做 token 预算控制"""
        if not history:
            return ""
        
        # 滑动窗口：完整保留最近 MAX_HISTORY_ROUNDS 轮（1轮 = 一问一答 = 2条消息）
        window = history[-self.MAX_HISTORY_ROUNDS * 2:]
        older = history[:-self.MAX_HISTORY_ROUNDS * 2]
        
        # 超出窗口的早期对话用 LLM 压缩为摘要
        summary = ""
        if older and self._llm_ready:
            summary = self._summarize_history(older)
        
        lines = []
        if summary:
            lines.append(f"[对话摘要] {summary}")
        for msg in window:
            role = "用户" if msg.get("role") == "user" else "助手"
            content = str(msg.get("content", "")).strip()
            if content:
                lines.append(f"{role}: {content[:200]}")
        
        text = "\n".join(lines)
        
        # Token 预算控制：超长时从最旧的对话开始丢弃，摘要与最近消息优先保留
        while len(text) > self.MAX_HISTORY_CHARS and len(lines) > (1 if summary else 0) + 2:
            lines.pop(1)
            text = "\n".join(lines)
        
        return text
    
    def _call_deepseek_stream(self, prompt):
        """流式调用 LLM，逐块 yield 生成的文本"""
        try:
            import requests as req
            headers = {
                "Authorization": f"Bearer {self.api_key}",
                "Content-Type": "application/json"
            }
            data = {
                "model": self.model,
                "messages": [{"role": "user", "content": prompt}],
                "temperature": 0,
                "max_tokens": 1024,
                "stream": True
            }
            resp = req.post(
                f"{self.base_url}/chat/completions",
                headers=headers,
                json=data,
                timeout=120,
                stream=True,
                proxies={"http": None, "https": None}
            )
            if resp.status_code != 200:
                print(f"LLM API error {resp.status_code}: {resp.text[:200]}")
                return
            for line in resp.iter_lines(decode_unicode=True):
                if not line or not line.startswith("data:"):
                    continue
                payload = line[5:].strip()
                if payload == "[DONE]":
                    break
                try:
                    delta = json.loads(payload)["choices"][0]["delta"].get("content", "")
                    if delta:
                        yield delta
                except Exception:
                    continue
        except Exception as e:
            print(f"LLM stream call failed: {e}")
            return
    
    def query_stream(self, question, document_ids=None, history=None):
        """流式问答：先检索相关文档，再流式生成回答。无 API Key 时降级为一次性返回。"""
        self.last_stream_sources = []
        similar_chunks = []
        try:
            similar_chunks = self.document_processor.search_similar(question, document_ids, top_k=5)
        except Exception as e:
            print(f"Search error: {e}")
        
        sources = []
        for hit in similar_chunks:
            try:
                sources.append({
                    "document_id": hit.get('entity', {}).get('document_id', ''),
                    "content": hit.get('entity', {}).get('content', ''),
                    "score": max(0, min(1, 1 - hit.get('distance', 0) / 2))
                })
            except:
                pass
        self.last_stream_sources = sources
        
        context = "\n\n---\n\n".join([s['content'][:self.MAX_SOURCE_CHARS] for s in sources]) if sources else ""
        history_text = self._build_history_text(history)
        
        if self._llm_ready:
            if context:
                prompt = f"你是一个文档问答助手。请根据以下文档内容和对话历史，用中文回答用户问题。\n\n文档内容：\n{context}\n\n对话历史：\n{history_text}\n\n用户问题：{question}\n\n请简洁回答："
            elif history_text:
                prompt = f"你是一个智能助手。请结合对话历史回答用户问题。\n\n对话历史：\n{history_text}\n\n用户问题：{question}\n\n请简洁回答："
            else:
                prompt = question
            for chunk in self._call_deepseek_stream(prompt):
                yield chunk
            return
        
        # 降级：无 API Key，直接返回检索结果
        if sources:
            lines = [f"找到 {len(sources)} 个相关文档片段：\n"]
            for i, s in enumerate(sources, 1):
                preview = s['content'][:300].replace('\n', ' ')
                lines.append(f"【片段{i}】（相似度 {s['score']*100:.0f}%）\n{preview}...\n")
            lines.append("\n配置 API Key 可启用 AI 智能回答。")
            yield "\n".join(lines)
        else:
            yield "未找到相关文档。请先上传文档，然后基于文档内容提问。"
    
    def _cache_key(self, question, doc_ids):
        raw = question + (",".join(sorted(doc_ids)) if doc_ids else "")
        return f"qa:{hashlib.md5(raw.encode()).hexdigest()}"
    
    def query(self, question, document_ids=None, history=None):
        start_time = time.time()
        
        # 带对话历史时不走缓存，保证上下文回答的准确性
        ck = None
        if not history:
            ck = self._cache_key(question, document_ids)
            if self.redis_client:
                try:
                    cached = self.redis_client.get(ck)
                    if cached:
                        return json.loads(cached)
                except:
                    pass
        
        similar_chunks = []
        try:
            similar_chunks = self.document_processor.search_similar(question, document_ids, top_k=5)
        except Exception as e:
            print(f"Search error: {e}")
        
        sources = []
        for hit in similar_chunks:
            try:
                sources.append({
                    "document_id": hit.get('entity', {}).get('document_id', ''),
                    "content": hit.get('entity', {}).get('content', ''),
                    "score": max(0, min(1, 1 - hit.get('distance', 0) / 2))
                })
            except:
                pass
        
        context = "\n\n---\n\n".join([s['content'][:self.MAX_SOURCE_CHARS] for s in sources]) if sources else ""
        
        # 记忆策略：滑动窗口 + 摘要记忆 + token 预算控制
        history_text = self._build_history_text(history)
        
        # Try LLM first
        answer = None
        if self._llm_ready and context:
            prompt = f"你是一个文档问答助手。请根据以下文档内容和对话历史，用中文回答用户问题。\n\n文档内容：\n{context}\n\n对话历史：\n{history_text}\n\n用户问题：{question}\n\n请简洁回答："
            answer = self._call_deepseek(prompt)
        elif self._llm_ready and history_text:
            prompt = f"你是一个智能助手。请结合对话历史回答用户问题。\n\n对话历史：\n{history_text}\n\n用户问题：{question}\n\n请简洁回答："
            answer = self._call_deepseek(prompt)
        elif self._llm_ready:
            answer = self._call_deepseek(question)
        
        # Fallback
        if not answer:
            if sources:
                lines = [f"找到 {len(sources)} 个相关文档片段：\n"]
                for i, s in enumerate(sources, 1):
                    preview = s['content'][:300].replace('\n', ' ')
                    lines.append(f"【片段{i}】（相似度 {s['score']*100:.0f}%）\n{preview}...\n")
                lines.append("\n配置 API Key 可启用 AI 智能回答。")
                answer = "\n".join(lines)
            else:
                answer = "未找到相关文档。请先上传文档，然后基于文档内容提问。"
        
        elapsed = round((time.time() - start_time) * 1000)
        result = {
            "answer": answer,
            "sources": sources,
            "response_time": elapsed,
            "is_cached": False
        }
        
        if self.redis_client and ck:
            try:
                self.redis_client.setex(ck, self.cache_ttl, json.dumps(result, ensure_ascii=False))
            except:
                pass
        
        return result
