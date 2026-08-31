import os
import time
from document_processor import DocumentProcessor
import redis
import json
import hashlib

class QAEngine:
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
        
        context = "\n\n---\n\n".join([s['content'][:500] for s in sources]) if sources else ""
        
        # 构造对话历史文本（最多保留最近 6 轮）
        history_text = ""
        if history:
            lines = []
            for msg in history[-6:]:
                role = "用户" if msg.get("role") == "user" else "助手"
                content = str(msg.get("content", ""))[:200]
                lines.append(f"{role}: {content}")
            history_text = "\n".join(lines)
        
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
