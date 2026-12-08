# ObraFácil · Estoque e vendas

Sistema local para lojas de material de construção, com catálogo e categorias, custo e margem, caixa com leitura de código de barras, etiquetas compactas, alertas de estoque mínimo e relatórios de vendas.

## Requisitos

- Java 25
- Docker com Compose (para o PostgreSQL local)
- Maven 3.9+

O navegador acessa a aplicação em `http://localhost:8080`. A aplicação não depende de serviços externos para cadastrar produtos ou registrar vendas. Os arquivos da interface e a biblioteca de geração de códigos de barras são servidos localmente.

## Iniciar

```sh
docker-compose up -d
mvn spring-boot:run
```

O PostgreSQL local mantém os dados entre reinicializações no volume `materiais_data` e publica a porta `5433` para evitar conflito com instalações locais de PostgreSQL. Se seu Docker usa o Compose v2, o comando equivalente é `docker compose up -d`. O login do banco pode ser alterado definindo `DB_PASSWORD` antes de iniciar o Compose e `DATABASE_PASSWORD` para a aplicação.

## Sincronização horária com Neon/PostgreSQL

Crie uma base PostgreSQL na nuvem (por exemplo, Neon) e configure a aplicação:

```sh
SYNC_ENABLED=true
SYNC_DATABASE_URL='jdbc:postgresql://HOST/BASE?sslmode=require'
SYNC_DATABASE_USER='USUARIO'
SYNC_DATABASE_PASSWORD='SENHA'
```

As vendas e alterações de produtos/categorias ficam numa fila local. O processo agendado envia eventos pendentes uma vez por hora e tenta novamente quando a rede ou o servidor não estão disponíveis. A sincronização deste MVP envia os dados locais para a nuvem; não baixa alterações feitas diretamente na base remota. Para vários caixas, será necessário definir um identificador por instalação e implementar resolução de conflitos/replicação bidirecional antes de compartilhar a mesma base.

## Etiquetas

Na tela Etiquetas, selecione produtos, informe quantas cópias imprimir e configure largura e altura em milímetros. O padrão de 38 × 20 mm é adequado para etiquetas compactas; para peças muito pequenas, faça uma impressão de teste, pois o tamanho mínimo legível depende da impressora, da etiqueta e do comprimento do código. Produtos sem código próprio usam o identificador interno como código Code 128.

## Relatórios

Os relatórios mostram faturamento, custo, lucro bruto e vendas nos períodos diário, semanal, mensal, trimestral, semestral e anual, com total e número de vendas por forma de pagamento. No fechamento, é obrigatório escolher dinheiro, Pix, cartão de débito, cartão de crédito, transferência, crediário ou outro. O custo de cada linha é copiado para a venda, preservando o cálculo histórico da margem quando o custo do cadastro mudar.

## Estrutura

- `src/main/java`: API Spring Boot, persistência, vendas e sincronização horária
- `src/main/resources/static`: interface local responsiva
- `compose.yaml`: PostgreSQL local

O projeto declara Java 25 no Maven, conforme a arquitetura solicitada.
# material-construcao
