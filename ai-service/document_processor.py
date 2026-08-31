import os
import re
import hashlib
from PyPDF2 import PdfReader
from docx import Document as DocxDocument
from pymilvus import MilvusClient, DataType
import time

class DocumentProcessor:
    def __init__(self):
        self.embedding_model = None
        self.use_real_model = False
        self._try_load_model()
        
        try:
            milvus_host = os.environ.get("MILVUS_HOST", "localhost")
            self.milvus_client = MilvusClient(uri=f"http://{milvus_host}:19530")
            self._init_collection()
        except Exception as e:
            print(f"Failed to connect to Milvus: {e}")
            self.milvus_client = None
    
    def _try_load_model(self):
        if os.environ.get("SKIP_MODEL_DOWNLOAD"):
            print("SKIP_MODEL_DOWNLOAD set, using mock embeddings")
            return
        try:
            from sentence_transformers import SentenceTransformer
        except ImportError as e:
            print(f"sentence-transformers not installed: {e}")
            print("Using mock embedding - install sentence-transformers for better results")
            return
            
        # Try loading with a short timeout to avoid hanging on network issues
        from concurrent.futures import ThreadPoolExecutor, TimeoutError as FuturesTimeout
        executor = ThreadPoolExecutor(max_workers=1)
        future = executor.submit(lambda: SentenceTransformer('all-MiniLM-L6-v2'))
        try:
            self.embedding_model = future.result(timeout=8)
            self.use_real_model = True
            print("Sentence-transformers model loaded successfully")
        except FuturesTimeout:
            print("Model download timed out (network blocked), using mock embeddings")
            future.cancel()
        except Exception as e:
            print(f"Failed to load model: {e}")
            print("Using mock embeddings for demonstration")
        finally:
            executor.shutdown(wait=False)
    
    def _collection_exists(self, name):
        try:
            self.milvus_client.describe_collection(name)
            return True
        except:
            return False

    def _init_collection(self):
        if not self.milvus_client:
            return
        collection_name = "document_chunks"
        if not self._collection_exists(collection_name):
            try:
                # pymilvus 2.3.x MilvusClient API: dimension is required
                self.milvus_client.create_collection(
                    collection_name=collection_name,
                    dimension=384,
                    primary_field_name="id",
                    id_type="string",
                    vector_field_name="embedding",
                    metric_type="L2",
                    auto_id=False,
                    max_length=64
                )
                print(f"Collection '{collection_name}' created")
                try:
                    self.milvus_client.create_index(
                        collection_name=collection_name,
                        field_name="embedding",
                        index_type="IVF_FLAT",
                        metric_type="L2",
                        params={"nlist": 128}
                    )
                except:
                    pass  # index optional, brute-force search works too
            except Exception as e:
                print(f"Failed to create collection: {e}")

    def _mock_embedding(self, text):
        hash_val = int(hashlib.md5(text.encode()).hexdigest(), 16)
        embedding = []
        for i in range(384):
            embedding.append((hash_val + i * 12345) % 1000 / 1000)
        return embedding
    
    def extract_text_from_pdf(self, file_path):
        text = ""
        with open(file_path, "rb") as f:
            reader = PdfReader(f)
            for page in reader.pages:
                text += page.extract_text() or ""
        return text
    
    def extract_text_from_docx(self, file_path):
        doc = DocxDocument(file_path)
        text = "\n".join([paragraph.text for paragraph in doc.paragraphs])
        return text
    
    def extract_text_from_txt(self, file_path):
        with open(file_path, "r", encoding="utf-8", errors="ignore") as f:
            return f.read()
    
    def process_document(self, file_path):
        ext = file_path.split(".")[-1].lower()
        
        if ext == "pdf":
            text = self.extract_text_from_pdf(file_path)
        elif ext == "docx":
            text = self.extract_text_from_docx(file_path)
        elif ext == "doc":
            text = self.extract_text_from_docx(file_path)
        elif ext == "txt":
            text = self.extract_text_from_txt(file_path)
        else:
            raise ValueError(f"Unsupported file type: {ext}")
        
        return self.split_text_into_chunks(text)
    
    def split_text_into_chunks(self, text, chunk_size=500, chunk_overlap=50):
        text = re.sub(r'\s+', ' ', text).strip()
        chunks = []
        
        start = 0
        while start < len(text):
            end = start + chunk_size
            if end < len(text):
                last_period = text.rfind('.', start, end)
                if last_period > start + chunk_size // 2:
                    end = last_period + 1
                else:
                    last_space = text.rfind(' ', start, end)
                    if last_space > start:
                        end = last_space + 1
            
            chunk = text[start:end].strip()
            if chunk:
                chunks.append(chunk)
            
            start = end - chunk_overlap
        
        return chunks
    
    def store_vectors(self, document_id, chunks):
        if not self.milvus_client:
            return
        
        collection_name = "document_chunks"
        entities = []
        
        for i, chunk in enumerate(chunks):
            if self.use_real_model and self.embedding_model:
                embedding = self.embedding_model.encode(chunk).tolist()
            else:
                embedding = self._mock_embedding(chunk)
            
            entity = {
                "id": f"{document_id}_{i}",
                "document_id": document_id,
                "content": chunk[:4096],
                "embedding": embedding
            }
            entities.append(entity)
        
        if entities:
            self.milvus_client.insert(collection_name=collection_name, data=entities)
    
    def delete_document_vectors(self, document_id):
        if not self.milvus_client:
            return
        
        collection_name = "document_chunks"
        self.milvus_client.delete(
            collection_name=collection_name,
            filter=f'document_id == "{document_id}"'
        )
    
    def search_similar(self, query_text, document_ids=None, top_k=5):
        if not self.milvus_client:
            return []
        
        collection_name = "document_chunks"
        
        if self.use_real_model and self.embedding_model:
            query_embedding = self.embedding_model.encode(query_text).tolist()
        else:
            query_embedding = self._mock_embedding(query_text)
        
        search_params = {
            "metric_type": "L2",
            "params": {"nprobe": 10}
        }
        
        filter_expr = None
        if document_ids and len(document_ids) > 0:
            ids_str = '", "'.join(document_ids)
            filter_expr = f'document_id in ["{ids_str}"]'
        
        try:
            results = self.milvus_client.search(
                collection_name=collection_name,
                data=[query_embedding],
                limit=top_k,
                filter=filter_expr,
                search_params=search_params,
                output_fields=["document_id", "content"]
            )
            return results[0]
        except Exception as e:
            print(f"Search failed: {e}")
            return []
