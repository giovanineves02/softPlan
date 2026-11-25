# Analytics ETL

Este serviço Python recebe lotes do backend Java, normaliza os dados e calcula
indicadores e insights.

## Executar no Windows

Execute os comandos a partir da pasta `sofplan` para manter o banco SQLite
relativo (`etl.db`) no mesmo local usado anteriormente:

```powershell
py -m venv .\CienciaD\.venv
.\CienciaD\.venv\Scripts\python.exe -m pip install -r .\CienciaD\analytics-python\requirements.txt
.\CienciaD\.venv\Scripts\python.exe .\CienciaD\analytics-python\api.py
```

Configure `DATABASE_URL` e `ETL_API_KEY` no arquivo `.env` desta pasta. A chave
`ETL_API_KEY` deve ser a mesma configurada no backend Java.

## Endpoints

- `GET http://localhost:8000/saude`: verifica se o serviço está disponível.
- `POST http://localhost:8000/etl`: processa um lote enviado pelo backend e
  exige o cabeçalho `X-ETL-Key`.
- `POST http://localhost:8000/testar`: processa dados manualmente para testes
  (também exige o cabeçalho `X-ETL-Key`).

Por padrão o serviço escuta só em `127.0.0.1`. Para aceitar conexões de outra
máquina, defina `ETL_HOST=0.0.0.0` no `.env`.
