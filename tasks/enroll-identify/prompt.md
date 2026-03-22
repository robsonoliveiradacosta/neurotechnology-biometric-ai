escreva um PRD com as seguites tarefas:
* minio (container docker), bucket faces, as fotos devem ser enviadas para minio nesse formato:  2026/10/30/<UUID>.extensao_imagem
* banco de dados postgres (container docker), tabela photos, colunas id primary key, string hash, string bucket, string content_type, string size.
  tabela faces, colunas uuid primary key, template bytearray. faces tem uma lista de photos.
* ao fazer o enroll de uma lista de imagens, deve salvar nas tabelas faces e photos, depois enviar as imagens para o minio, caso ocorra algum erro
  deve fazer rollback e remover imagens minio se enviadas.
* ao chamar identify deve retornar o UUID, score e mais as urls das fotos.