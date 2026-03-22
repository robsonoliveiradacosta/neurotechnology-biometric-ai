# PRD — Persistência de Faces com MinIO e PostgreSQL

## Visão Geral

Evoluir o serviço de biometria facial para persistir as imagens enviadas no MinIO e os metadados no PostgreSQL, garantindo consistência transacional entre ambos. O endpoint `identify` passa a retornar também as URLs das fotos associadas ao sujeito identificado.

---

## 1. Infraestrutura

### 1.1 MinIO (Object Storage)

| Item | Detalhe |
|------|---------|
| Runtime | Container Docker (imagem `minio/minio`) |
| Bucket | `faces` (criado automaticamente na inicialização) |
| Padrão de chave | `YYYY/MM/DD/<UUID>.<extensão>` — ex: `2026/10/30/a1b2c3d4-…-.jpg` |
| Porta API | 9000 |
| Porta Console | 9001 |
| Credenciais dev | `minioadmin` / `minioadmin` |

### 1.2 PostgreSQL

| Item | Detalhe |
|------|---------|
| Runtime | Container Docker (imagem `postgres:16`) |
| Database | `biometric` |
| Porta | 5432 |
| Credenciais dev | `biometric` / `biometric` |

---

## 2. Modelo de Dados (PostgreSQL)

### Tabela `faces`

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `uuid` | `UUID` | `PRIMARY KEY` | Identificador único do sujeito |
| `template` | `BYTEA` | `NOT NULL` | Template biométrico extraído pelo Neurotec SDK |

### Tabela `photos`

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| `id` | `BIGINT` | `PRIMARY KEY`, auto-increment | Identificador da foto |
| `face_uuid` | `UUID` | `FOREIGN KEY → faces(uuid)`, `NOT NULL` | Referência ao sujeito |
| `hash` | `VARCHAR(64)` | `NOT NULL` | Hash SHA-256 do conteúdo da imagem |
| `bucket` | `VARCHAR(255)` | `NOT NULL` | Nome do bucket MinIO (`faces`) |
| `key` | `VARCHAR(512)` | `NOT NULL` | Chave completa do objeto no MinIO |
| `content_type` | `VARCHAR(100)` | `NOT NULL` | MIME type da imagem (ex: `image/jpeg`) |
| `size` | `BIGINT` | `NOT NULL` | Tamanho em bytes |

**Relacionamento:** `faces` 1 ← N `photos` (uma face possui várias fotos).

---

## 3. Fluxo de Enroll (atualizado)

```
Cliente                    FaceResource          FaceService          Neurotec       PostgreSQL        MinIO
  │── POST /v1/faces/enroll ──▶│                     │                  │               │               │
  │   (multipart images)       │── enroll(req) ─────▶│                  │               │               │
  │                            │                     │── criar subject ─▶│              │               │
  │                            │                     │◀─ template + ID ──│              │               │
  │                            │                     │                  │               │               │
  │                            │                     │── BEGIN TX ──────────────────────▶│               │
  │                            │                     │── INSERT faces ──────────────────▶│               │
  │                            │                     │── INSERT photos (N) ─────────────▶│               │
  │                            │                     │                  │               │               │
  │                            │                     │── PUT objects (N) ───────────────────────────────▶│
  │                            │                     │                  │               │               │
  │                            │                     │   [sucesso]      │               │               │
  │                            │                     │── COMMIT TX ─────────────────────▶│               │
  │                            │                     │                  │               │               │
  │                            │                     │   [erro em qualquer etapa]       │               │
  │                            │                     │── ROLLBACK TX ───────────────────▶│               │
  │                            │                     │── DELETE objects enviados ────────────────────────▶│
  │◀── 201 { uuid, message } ─│◀─────────────────────│                  │               │               │
```

### Passos detalhados

1. Receber imagens via `multipart/form-data`.
2. Submeter ao Neurotec cluster para extração de template e enrollment.
3. Gerar UUID para o sujeito.
4. Iniciar transação no PostgreSQL.
5. Inserir registro na tabela `faces` (uuid + template).
6. Para cada imagem:
   - Calcular SHA-256.
   - Determinar content-type e tamanho.
   - Inserir registro na tabela `photos`.
   - Fazer upload para o MinIO no caminho `YYYY/MM/DD/<UUID_foto>.<ext>`.
   - Manter lista das chaves enviadas ao MinIO.
7. Se tudo OK → commit da transação.
8. Se qualquer etapa falhar:
   - Rollback da transação PostgreSQL.
   - Remover do MinIO todos os objetos que já foram enviados (compensação).
   - Lançar exceção apropriada.

---

## 4. Fluxo de Identify (atualizado)

### Response atualizado

```json
[
  {
    "id": "a1b2c3d4-...",
    "score": 1234,
    "photos": [
      "http://minio-host:9000/faces/2026/10/30/img1-uuid.jpg",
      "http://minio-host:9000/faces/2026/10/30/img2-uuid.png"
    ]
  }
]
```

### Passos detalhados

1. Receber imagem via `multipart/form-data`.
2. Submeter ao Neurotec cluster para identificação.
3. Para cada match retornado:
   - Consultar a tabela `photos` pelo `face_uuid`.
   - Gerar URLs pré-assinadas (presigned URLs) ou URLs públicas para cada foto.
4. Retornar lista de `IdentifyResponse` com `id`, `score` e `photos`.

---

## 5. Configuração (`application.properties`)

```properties
# MinIO
minio.endpoint=http://localhost:9000
minio.access-key=minioadmin
minio.secret-key=minioadmin
minio.bucket=faces

# PostgreSQL (Quarkus Datasource)
quarkus.datasource.db-kind=postgresql
quarkus.datasource.username=biometric
quarkus.datasource.password=biometric
quarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/biometric

# Hibernate ORM (apenas validação, schema gerenciado pelo Flyway)
quarkus.hibernate-orm.database.generation=validate

# Flyway
quarkus.flyway.migrate-at-start=true
```

---

## 6. Docker Compose

Adicionar `docker-compose.yml` na raiz do projeto com os serviços:

| Serviço | Imagem | Portas | Volumes |
|---------|--------|--------|---------|
| `minio` | `minio/minio:RELEASE.2025-09-07T16-13-09Z` | `9000:9000`, `9001:9001` | `minio-data:/data` |
| `postgres` | `postgres:18.3-alpine3.23` | `5432:5432` | `postgres-data:/var/lib/postgresql/data` |

---

## 7. Migrações de Schema (Flyway)

Usar **Flyway** para gerenciar o schema do banco de dados. O Hibernate fica apenas no modo `validate` (verifica que as entidades estão alinhadas com o schema, mas não altera tabelas).

### Migrations

| Arquivo | Descrição |
|---------|-----------|
| `V1__create_faces_table.sql` | Cria tabela `faces` (uuid, template) |
| `V2__create_photos_table.sql` | Cria tabela `photos` (id, face_uuid FK, hash, bucket, key, content_type, size) |

**Localização:** `src/main/resources/db/migration/` (padrão Flyway).

**Justificativa:** `hibernate-orm.database.generation=update` é aceitável para prototipagem, mas em produção o Flyway garante migrações versionadas, reprodutíveis e auditáveis. Isso evita surpresas quando o schema muda entre deploys.

---

## 8. Dependências Maven (novas)

| Dependência | Finalidade |
|-------------|-----------|
| `quarkus-jdbc-postgresql` | Driver JDBC PostgreSQL |
| `quarkus-hibernate-orm-panache` | ORM + Repository pattern |
| `quarkus-flyway` | Migrações de schema do banco de dados |
| `quarkus-hibernate-validator` | (já existe) Validação |
| `io.minio:minio` | SDK Java do MinIO |

---

## 9. Novas Classes / Alterações

### Novas entidades

| Classe | Pacote | Descrição |
|--------|--------|-----------|
| `FaceEntity` | `com.example.biometric.entity` | Entidade JPA para tabela `faces` |
| `PhotoEntity` | `com.example.biometric.entity` | Entidade JPA para tabela `photos` |

### Novos repositórios

| Classe | Pacote | Descrição |
|--------|--------|-----------|
| `FaceRepository` | `com.example.biometric.repository` | Panache Repository para `FaceEntity` |
| `PhotoRepository` | `com.example.biometric.repository` | Panache Repository para `PhotoEntity` |

### Novo serviço

| Classe | Pacote | Descrição |
|--------|--------|-----------|
| `StorageService` | `com.example.biometric.service` | Upload/delete de objetos no MinIO, geração de URLs |

### Alterações em classes existentes

| Classe | Alteração |
|--------|-----------|
| `FaceService` | Orquestrar persistência (Neurotec + PostgreSQL + MinIO) com rollback compensatório |
| `EnrollResponse` | Adicionar campo `uuid` (String) |
| `IdentifyResponse` | Adicionar campo `photos` (List&lt;String&gt;) com as URLs das imagens |

---

## 10. Testes

### Testes unitários

- `StorageServiceTest` — upload, delete, geração de URL (MinIO mockado).
- `EnrollResponseSerializationTest` — atualizar para incluir campo `uuid`.
- `IdentifyResponseSerializationTest` — atualizar para incluir campo `photos`.

### Testes de integração (HTTP)

- `FaceResourceEnrollTest` — atualizar mocks para validar que o fluxo completo (Neurotec + DB + MinIO) é chamado.
- `FaceResourceIdentifyTest` — validar que `photos` é retornado no JSON de resposta.

### Testes de rollback

- Simular falha no upload MinIO após INSERT no PostgreSQL → verificar que o rollback ocorre e as fotos parcialmente enviadas são removidas.
- Simular falha no INSERT do PostgreSQL → verificar que nenhum objeto é enviado ao MinIO.

---

## 11. Critérios de Aceite

1. `POST /v1/faces/enroll` com N imagens persiste os dados no PostgreSQL e faz upload das N imagens no MinIO no formato `YYYY/MM/DD/<UUID>.<ext>`.
2. Em caso de falha em qualquer etapa do enroll, nenhum dado parcial permanece no PostgreSQL nem no MinIO.
3. `POST /v1/faces/identify` retorna `id`, `score` e a lista de `photos` (URLs) para cada match.
4. Os containers MinIO e PostgreSQL são provisionados via `docker-compose.yml`.
5. Todos os testes existentes continuam passando (com ajustes nos DTOs).
6. Novos testes cobrem os fluxos de persistência e rollback.
