FROM python:3.12-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

RUN mkdir -p /app/instance

EXPOSE 5000

CMD ["gunicorn", "-w", "1", "--worker-class", "gthread", "--threads", "32", "--timeout", "30", "--keep-alive", "2", "-b", "0.0.0.0:5000", "run:app"]
