# MahaCare AI/ML risk service (optional)

Install:

```
cd ai-service
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --port 8001
```

Spring Boot calls `http://localhost:8001/predict`. If this service is down, the Java explainable model is used automatically.
