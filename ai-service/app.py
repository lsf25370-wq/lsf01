from fastapi import FastAPI, File, UploadFile, Form, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from typing import List, Optional
import os
import json
import uuid
from dotenv import load_dotenv
load_dotenv()

app = FastAPI(title="Smart Doc QA - AI Service", version="1.0.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

document_processor = None
qa_engine = None

def get_document_processor():
    global document_processor
    if document_processor is None:
        from document_processor import DocumentProcessor
        document_processor = DocumentProcessor()
    return document_processor

def get_qa_engine():
    global qa_engine
    if qa_engine is None:
        from qa_engine import QAEngine
        qa_engine = QAEngine()
    return qa_engine

class QAAnswer(BaseModel):
    answer: str
    sources: List[dict] = []
    response_time: Optional[float] = None
    is_cached: bool = False

class DocumentProcessResponse(BaseModel):
    document_id: str
    status: str
    message: str
    chunk_count: int = 0

@app.post("/api/ai/process-document", response_model=DocumentProcessResponse)
async def process_document(document_id: str = Form(...), file: UploadFile = File(...)):
    try:
        processor = get_document_processor()
        
        temp_dir = "temp_uploads"
        os.makedirs(temp_dir, exist_ok=True)
        
        file_ext = file.filename.split(".")[-1].lower()
        temp_filename = f"{uuid.uuid4()}.{file_ext}"
        temp_path = os.path.join(temp_dir, temp_filename)
        
        with open(temp_path, "wb") as buffer:
            buffer.write(await file.read())
        
        chunks = processor.process_document(temp_path)
        chunk_count = len(chunks)
        
        if chunk_count > 0:
            processor.store_vectors(document_id, chunks)
        
        os.remove(temp_path)
        
        return DocumentProcessResponse(
            document_id=document_id,
            status="success",
            message=f"Document processed successfully, {chunk_count} chunks created",
            chunk_count=chunk_count
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/api/ai/query", response_model=QAAnswer)
async def query(question: str = Form(...), document_ids: Optional[str] = Form(None), history: Optional[str] = Form(None)):
    try:
        engine = get_qa_engine()
        
        doc_ids = None
        if document_ids:
            doc_ids = [id.strip() for id in document_ids.strip("[]").split(",")]
        
        history_list = None
        if history:
            try:
                parsed = json.loads(history)
                if isinstance(parsed, list):
                    history_list = parsed
            except:
                pass
        
        result = engine.query(question, doc_ids, history_list)
        
        return QAAnswer(
            answer=result.get("answer", "抱歉，暂时无法回答您的问题"),
            sources=result.get("sources", []),
            response_time=result.get("response_time"),
            is_cached=result.get("is_cached", False)
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/api/ai/query-stream")
async def query_stream(question: str = Form(...), document_ids: Optional[str] = Form(None),
                       history: Optional[str] = Form(None)):
    """SSE 流式问答接口"""
    def event_stream():
        engine = get_qa_engine()
        
        doc_ids = None
        if document_ids:
            doc_ids = [id.strip() for id in document_ids.strip("[]").split(",")]
        
        history_list = None
        if history:
            try:
                parsed = json.loads(history)
                if isinstance(parsed, list):
                    history_list = parsed
            except:
                pass
        
        for chunk in engine.query_stream(question, doc_ids, history_list):
            yield f"data: {json.dumps({'type': 'chunk', 'content': chunk}, ensure_ascii=False)}\n\n"
        yield f"data: {json.dumps({'type': 'sources', 'sources': engine.last_stream_sources}, ensure_ascii=False)}\n\n"
        yield "data: [DONE]\n\n"
    
    return StreamingResponse(event_stream(), media_type="text/event-stream",
                             headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"})


@app.delete("/api/ai/delete-document/{document_id}")
async def delete_document(document_id: str):
    try:
        processor = get_document_processor()
        processor.delete_document_vectors(document_id)
        return {"status": "success", "message": "Document vectors deleted"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/api/ai/health")
async def health_check():
    return {"status": "healthy"}

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
