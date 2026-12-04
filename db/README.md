# Integração da Cinemateca no PostgreSQL

Use a string de conexão PostgreSQL da branch de teste do Neon em `NEON_TEST_DATABASE_URL`. Use a URL JDBC da mesma branch como `DB_URL` do backend. No backend de teste, defina `JPA_DDL_AUTO=validate` para que o Hibernate confira o schema.

## Migração e prévia

```powershell
$env:PGCLIENTENCODING = 'UTF8'
$OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
$arquivo = 'C:\caminho\cinemateca-guarnice-generos-mapeados.json'
psql -X "$env:NEON_TEST_DATABASE_URL" -v ON_ERROR_STOP=1 -f db/migrations/001_cinemateca.sql
node scripts/cinemateca-importar.mjs $arquivo | psql -X "$env:NEON_TEST_DATABASE_URL"
```

A prévia informa as contagens de inserção, atualização e conflitos. O importador reconhece a identidade já gravada e URLs de mídia com um identificador compatível. Registros com o mesmo título e sem identidade confirmada aparecem como conflitos. Para reconciliá-los, use `--mapa-obras <arquivo.json>` com um objeto cujas chaves são IDs externos e cujos valores são IDs internos já verificados, por exemplo `{"277":42}`. Use `null` para confirmar que um registro ainda sem vínculo deve ser criado como obra distinta.

Depois de revisar a prévia, execute novamente o comando com `--aplicar`. Para resolver nomes de arquivo em URLs, inclua `--base-imagens <diretório-https/>` com a base confirmada do acervo. Sem essa opção, os nomes originais são preservados e as capas já cadastradas ficam disponíveis.

Repita a prévia depois da importação. Para o mesmo arquivo, ela deve indicar 922 atualizações e nenhuma inserção. Valide a ficha no catálogo, na busca e no Meu Uirá antes de aplicar a mesma sequência no banco usado pela aplicação.
