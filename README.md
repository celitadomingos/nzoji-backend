# Nzoji — Backend

API REST da plataforma Nzoji, desenvolvida no âmbito do Trabalho de Conclusão de Curso em Engenharia Informática no Instituto Superior Politécnico de Tecnologias e Ciências (ISPTEC), em Angola.

O backend gere utilizadores, perfis, validações institucionais, vagas, candidaturas, entrevistas, estágios e notificações. Também calcula as recomendações de vagas de estágio.

## 1. Tecnologias utilizadas

- Java 21 e Spring Boot 4.0.8
- Spring Security e JSON Web Tokens (JWT)
- Spring Data JPA e Hibernate
- PostgreSQL
- Apache Maven
- JUnit 5

O ficheiro `pom.xml` declara as versões e dependências do projecto.

## 2. Perfis de utilizador

| Perfil | Responsabilidades |
| --- | --- |
| Estudante | Gerir o perfil, consultar vagas e recomendações, submeter candidaturas e acompanhar o seu estado. |
| Empresa | Gerir o perfil empresarial, submeter propostas de vagas e avaliar candidaturas. |
| Extensão | Validar estudantes, empresas e vagas, e acompanhar os estágios. |
| Administrador | Gerir contas e operações administrativas da plataforma. |

O registo público destina-se a estudantes e empresas. O registo de estudantes exige um endereço de correio electrónico institucional com o domínio `@isptec.co.ao`.

## 3. Requisitos para execução local

- JDK 21
- Apache Maven ou Maven Wrapper, se incluído na revisão utilizada
- PostgreSQL
- Git e uma conta GitHub autorizada a consultar o repositório privado
- Serviço SMTP para testar funcionalidades que enviam correio electrónico

A API utiliza, por omissão, a porta `8080`.

## 4. Instalação e configuração

### 4.1. Clonar o repositório

Para aceder ao repositório privado, aceita o convite e autentica-te com a conta GitHub autorizada. Se a entrega indicar uma etiqueta ou um commit, selecciona essa revisão antes de prosseguir.

```bash
git clone https://github.com/celitadomingos/nzoji-backend.git
cd nzoji-backend
```

### 4.2. Preparar a base de dados

Numa sessão PostgreSQL com permissões para criar utilizadores e bases de dados, cria um utilizador e uma base de dados dedicados ao ambiente local. Substitui a palavra-passe exemplificativa por uma palavra-passe local.

```sql
CREATE USER nzoji_user WITH PASSWORD 'SUBSTITUIR_PELA_PALAVRA_PASSE_LOCAL';
CREATE DATABASE nzoji_db OWNER nzoji_user;
```

Na configuração analisada, a propriedade `spring.jpa.hibernate.ddl-auto=update` indica que o Hibernate actualiza o esquema no arranque. Para reproduzir uma base de dados de entrega, utiliza o script SQL ou as migrações que acompanharem a revisão, caso sejam fornecidos.

### 4.3. Configurar o ambiente

Define as propriedades abaixo em `src/main/resources/application.properties` com referências a variáveis de ambiente. Substitui as definições correspondentes que estiverem no ficheiro.

```properties
spring.datasource.url=${SPRING_DATASOURCE_URL}
spring.datasource.username=${SPRING_DATASOURCE_USERNAME}
spring.datasource.password=${SPRING_DATASOURCE_PASSWORD}
nzoji.jwt.secret=${NZOJI_JWT_SECRET}
spring.mail.username=${SPRING_MAIL_USERNAME:}
spring.mail.password=${SPRING_MAIL_PASSWORD:}
```

Num terminal Bash, exporta os valores para a sessão em que vais iniciar a aplicação. O exemplo gera uma chave JWT local com OpenSSL. O backend exige pelo menos 32 bytes em UTF-8.

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/nzoji_db'
export SPRING_DATASOURCE_USERNAME='nzoji_user'
export SPRING_DATASOURCE_PASSWORD='SUBSTITUIR_PELA_PALAVRA_PASSE_LOCAL'
export NZOJI_JWT_SECRET="$(openssl rand -hex 32)"
```

Para testar o envio de correio electrónico, configura o servidor SMTP e as credenciais de teste autorizadas. Os valores seguintes servem de exemplo.

```bash
export SPRING_MAIL_HOST='smtp.exemplo.com'
export SPRING_MAIL_PORT='587'
export SPRING_MAIL_USERNAME='utilizador@exemplo.com'
export SPRING_MAIL_PASSWORD='SUBSTITUIR_PELA_PALAVRA_PASSE_SMTP'
```

Confirma que `nzoji.frontend.url` corresponde ao endereço do frontend local e que a pasta indicada em `nzoji.upload.dir` está disponível para escrita. Se utilizares um ficheiro `.env` para guardar a configuração local, carrega as variáveis no ambiente de execução e mantém esse ficheiro fora do Git. Um eventual `.env.example` deve conter apenas exemplos fictícios.

## 5. Executar o backend

Na raiz do repositório, com o PostgreSQL em execução e as variáveis definidas, inicia a aplicação com Maven.

```bash
mvn spring-boot:run
```

Se a revisão incluir o Maven Wrapper, podes usar `./mvnw spring-boot:run` em Linux ou macOS, ou `.\mvnw.cmd spring-boot:run` em Windows.

O endereço de referência da API é `http://localhost:8080`.

## 6. Endpoints principais

| Método | Endpoint | Descrição |
| --- | --- | --- |
| POST | `/api/auth/register/student` | Registo de estudantes |
| POST | `/api/auth/register/company` | Registo de empresas |
| POST | `/api/auth/login` | Início de sessão |
| POST | `/api/auth/forgot-password` | Pedido de recuperação da palavra-passe |
| POST | `/api/auth/reset-password` | Redefinição da palavra-passe |
| GET | `/api/students/me/recommended-jobs` | Consulta de vagas recomendadas para o estudante autenticado |

As operações protegidas exigem um token JWT e as permissões do perfil aplicável.

```http
Authorization: Bearer TOKEN_JWT
```

## 7. Recomendação inteligente de vagas

### 7.1. Elegibilidade

Antes de calcular a compatibilidade, o sistema verifica o curso elegível, o ano académico mínimo e as competências que a vaga define como eliminatórias. O estudante deve cumprir os requisitos eliminatórios para que a vaga seja considerada elegível.

### 7.2. Compatibilidade

Quando ambas as componentes podem ser avaliadas, a pontuação atribui 70% às competências valorizadas e 30% à correspondência entre os interesses do estudante e as áreas da vaga.

```text
Pontuação (%) = 100 × (0,70 × C + 0,30 × I)
```

- `C` é a proporção das competências valorizadas pela vaga que o estudante possui. São consideradas as competências preferenciais e as obrigatórias que não sejam eliminatórias. Cada competência é contabilizada uma única vez.
- `I` é a proporção das áreas da vaga que correspondem aos interesses profissionais declarados pelo estudante.

Se apenas uma componente puder ser avaliada, assume 100% do peso. Se nenhuma puder ser avaliada, a compatibilidade fica indeterminada. Uma componente avaliada sem correspondências tem proporção zero. A pontuação é arredondada a uma casa decimal.

### 7.3. Exemplo

Um estudante elegível possui três das quatro competências valorizadas pela vaga e declara interesses que correspondem a todas as áreas da vaga.

```text
Pontuação = 100 × (0,70 × 3/4 + 0,30 × 1)
Pontuação = 82,5%
```

As vagas elegíveis são ordenadas por pontuação decrescente. As vagas de compatibilidade indeterminada ficam no fim, e as vagas às quais o estudante já se candidatou são excluídas da recomendação.

### 7.4. Código de referência

- `src/main/java/ao/co/nzoji/service/JobEligibilityService.java`
- `src/main/java/ao/co/nzoji/controller/JobRecommendationController.java`
- `src/test/java/ao/co/nzoji/service/JobEligibilityServiceTest.java`

## 8. Testes

Para executar a classe de testes de elegibilidade e compatibilidade ou a totalidade dos testes, utiliza o comando correspondente na raiz do repositório.

```bash
mvn -Dtest=JobEligibilityServiceTest test
mvn test
```

A classe `JobEligibilityServiceTest` inclui cenários de cálculo da pontuação, requisitos eliminatórios, redistribuição do peso, compatibilidade indeterminada e normalização dos dados. Regista os resultados obtidos na revisão utilizada.

Para a validação funcional, utiliza contas autorizadas com dados fictícios para os perfis Estudante, Empresa, Extensão e Administrador. Confirma que o estudante consegue consultar as recomendações e que as demais operações respeitam as permissões de cada perfil.

## 9. Estrutura do projecto

```text
nzoji-backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/ao/co/nzoji/
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── model/
    │   │   ├── repository/
    │   │   ├── security/
    │   │   └── service/
    │   └── resources/application.properties
    └── test/java/ao/co/nzoji/
```

## 10. Segurança

- Autenticação com JWT e controlo de acesso aos recursos protegidos.
- Autorização por perfil no Spring Security.
- Armazenamento de palavras-passe sob a forma de hashes BCrypt.
- Validação institucional de estudantes e empresas.

Mantém fora do repositório os valores efectivos de palavras-passe, chaves JWT e credenciais SMTP, assim como dados pessoais, fotografias e documentos dos utilizadores. Utiliza configuração e dados fictícios nos exemplos de instalação e demonstração.

## 11. Repositórios e acesso

- [Backend do Nzoji](https://github.com/celitadomingos/nzoji-backend)
- [Frontend do Nzoji](https://github.com/Celita22/tccFront)

Ambos os repositórios são privados. A consulta pelo orientador e pelo júri depende de acesso concedido às respectivas contas GitHub.

## 12. Autoria

Projecto académico desenvolvido por Celita Domingos no âmbito do Trabalho de Conclusão de Curso em Engenharia Informática no Instituto Superior Politécnico de Tecnologias e Ciências (ISPTEC), Luanda, Angola, 2026.

## Referência técnica

- [Spring Boot — configuração externa](https://docs.spring.io/spring-boot/reference/features/external-config.html)
