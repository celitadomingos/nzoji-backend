
# Nzoji — Backend

API REST da plataforma **Nzoji**, desenvolvida no âmbito do Trabalho de Conclusão de Curso em Engenharia Informática no Instituto Superior Politécnico de Tecnologias e Ciências (ISPTEC), Angola.

O backend é responsável pela gestão dos utilizadores, perfis, validações institucionais, vagas, candidaturas, entrevistas, estágios, notificações e recomendação de oportunidades de estágio.

## 1. Tecnologias utilizadas

- Java 17
- Spring Boot
- Spring Security e JWT
- Spring Data JPA / Hibernate
- PostgreSQL
- Maven
- JUnit 5

As versões exactas das dependências encontram-se no ficheiro `pom.xml`.

## 2. Perfis de utilizador

O sistema contempla quatro perfis:

| Perfil | Responsabilidades |
|---|---|
| Estudante | Gerir perfil, consultar vagas, receber recomendações e candidatar-se. |
| Empresa | Gerir perfil empresarial, publicar propostas de vagas e avaliar candidaturas. |
| Extensão | Validar estudantes, empresas e vagas, e acompanhar estágios. |
| Administrador | Gerir contas e operações administrativas da plataforma. |

O registo público destina-se a estudantes e empresas. Os estudantes devem utilizar um endereço de correio electrónico institucional `@isptec.co.ao`.

## 3. Requisitos

Para executar o backend localmente:

- JDK compatível com o `pom.xml`
- Apache Maven ou Maven Wrapper
- PostgreSQL
- Git
- Serviço SMTP, quando necessário para funcionalidades de envio de e-mail

A API utiliza, por omissão, a porta `8080`.

## 4. Instalação

### 4.1. Clonar o repositório

```bash
git clone https://github.com/celitadomingos/nzoji-backend.git
cd nzoji-backend
```

Caso o repositório seja privado, é necessário possuir autorização de acesso.

### 4.2. Configurar a base de dados

No PostgreSQL, criar a base de dados:

```sql
CREATE USER nzoji_user WITH PASSWORD 'SENHA_LOCAL_SEGURA';
CREATE DATABASE nzoji_db OWNER nzoji_user;
```

Os valores apresentados são exemplos e devem ser substituídos por credenciais locais.

### 4.3. Configurar o ambiente

O projecto utiliza o ficheiro:

`src/main/resources/application.properties`

Para proteger informações sensíveis, recomenda-se a utilização de variáveis de ambiente:

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/nzoji_db'
export SPRING_DATASOURCE_USERNAME='nzoji_user'
export SPRING_DATASOURCE_PASSWORD='SENHA_LOCAL_SEGURA'
export NZOJI_JWT_SECRET='SEGREDO_ALEATORIO_FORTE'
```

Quando estiverem activos os serviços de e-mail:

```bash
export SPRING_MAIL_HOST='smtp.exemplo.com'
export SPRING_MAIL_PORT='587'
export SPRING_MAIL_USERNAME='utilizador@exemplo.com'
export SPRING_MAIL_PASSWORD='SENHA_SMTP'
```

Nota: confirmar que o `application.properties` utiliza as variáveis de ambiente e não contém credenciais reais publicadas.

## 5. Executar o backend

Com Maven:

```bash
mvn spring-boot:run
```

Ou, caso o Maven Wrapper esteja disponível:

```bash
./mvnw spring-boot:run
```

Após uma inicialização bem-sucedida, a API deverá estar acessível em:

`http://localhost:8080`

## 6. Endpoints principais

| Método | Endpoint | Descrição |
|---|---|---|
| POST | `/api/auth/register/student` | Registo de estudantes |
| POST | `/api/auth/register/company` | Registo de empresas |
| POST | `/api/auth/login` | Autenticação |
| POST | `/api/auth/forgot-password` | Recuperação da palavra-passe |
| POST | `/api/auth/reset-password` | Redefinição da palavra-passe |
| GET | `/api/students/me/recommended-jobs` | Consulta de vagas recomendadas |

Os endpoints protegidos exigem autenticação JWT.

Exemplo do cabeçalho HTTP:

```http
Authorization: Bearer TOKEN_JWT
```

## 7. Recomendação inteligente de vagas

O Nzoji utiliza um mecanismo de recomendação baseado em regras de elegibilidade e pontuação de compatibilidade.

### 7.1. Elegibilidade

Antes de calcular a compatibilidade, o sistema verifica:

- Curso académico elegível;
- Ano académico mínimo;
- Competências obrigatórias exigidas pela vaga.

Caso algum requisito eliminatório não seja cumprido, a vaga é considerada não elegível.

### 7.2. Compatibilidade

A pontuação considera:

- 70% — competências preferenciais;
- 30% — interesses profissionais.

Fórmula:

```text
Pontuação (%) = 100 × (0,70 × C + 0,30 × I)
```

Em que:

- `C` representa a proporção de competências preferenciais correspondentes;
- `I` representa a correspondência entre os interesses do estudante e a área da vaga.

Quando um critério de pontuação não está definido, a sua contribuição é igual a zero.

### 7.3. Exemplo

Um estudante apresenta:

- 3 de 4 competências preferenciais: 75%;
- Correspondência integral dos interesses: 100%.

```text
Pontuação = 100 × (0,70 × 0,75 + 0,30 × 1)

Pontuação = 82,5%
```

As vagas elegíveis são organizadas por pontuação decrescente, excluindo as oportunidades às quais o estudante já se candidatou.

### 7.4. Código de referência

- `src/main/java/ao/co/nzoji/service/JobEligibilityService.java`
- `src/main/java/ao/co/nzoji/controller/JobRecommendationController.java`
- `src/test/java/ao/co/nzoji/service/JobEligibilityServiceTest.java`

## 8. Testes automatizados

O backend inclui testes JUnit para verificar o mecanismo de elegibilidade e recomendação.

Executar os testes da recomendação:

```bash
mvn -Dtest=JobEligibilityServiceTest test
```

Executar todos os testes:

```bash
mvn test
```

O ficheiro `JobEligibilityServiceTest.java` contém cenários relacionados com:

- Cálculo da pontuação de compatibilidade;
- Verificação de competências obrigatórias;
- Ausência de critérios de pontuação;
- Normalização e correspondência de informações.

**Os resultados dos testes devem ser confirmados através da execução efectiva.**

## 9. Estrutura do projecto

```text
nzoji-backend/
├── pom.xml
├── mvnw
├── mvnw.cmd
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
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/ao/co/nzoji/
```

## 10. Segurança

O backend implementa mecanismos como:

- Autenticação baseada em JWT;
- Encriptação de palavras-passe com BCrypt;
- Autorização por perfil através do Spring Security;
- Validação institucional de estudantes e empresas;
- Controlo de acesso aos recursos protegidos.

**Não devem ser publicados:**

- Palavras-passe reais;
- Segredos JWT;
- Credenciais SMTP;
- Dados pessoais reais de estudantes;
- Documentos e fotografias armazenados na pasta `uploads/`.

## 11. Repositórios

**Backend:**  
https://github.com/celitadomingos/nzoji-backend

**Frontend:**  
https://github.com/Celita22/tccFront

## 12. Autoria

Projecto académico desenvolvido no âmbito do Trabalho de Conclusão de Curso em Engenharia Informática.

**Instituição:** Instituto Superior Politécnico de Tecnologias e Ciências — ISPTEC  
**Local:** Luanda, Angola  
**Ano:** 2026
