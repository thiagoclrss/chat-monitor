# Sistema de Monitoramento de Mensagens de Chat (Chat Monitor)

Aplicação distribuída que integra **Sockets TCP**, **gRPC (RPC)** e **MOM (RabbitMQ)** em um sistema de chat monitorado com interface gráfica em **JavaFX**.

---

## Arquitetura do Sistema

```text
[Usuário 1] ──┐
              ├── (Sockets TCP) ──> [Espião] ── (gRPC) ──> [MOM Gateway] ── (AMQP Topic) ──> [RabbitMQ]
[Usuário 2] ──┘                                                                                  │
                                                                                         (Pub/Sub: alerts.#)
                                                                                                 ▼
                                                                                            [Mediador]
```

### Componentes

1. **Usuários do Chat (`ChatSocketClient` / `ChatUserWindow`):** Conectam-se via Sockets TCP ao Espião para trocar mensagens em tempo real.
2. **Espião (`SpySocketServer` / `SpyGrpcClient` / `SpyWindow`):** Atua como intermediário (*man-in-the-middle*) da conversa. Repassa todas as mensagens entre os usuários, permite cadastrar/remover palavras suspeitas dinamicamente e, ao detectar uma ocorrência, dispara uma chamada **gRPC** assíncrona para o MOM Gateway.
3. **MOM Gateway (`MomGrpcServer` / `MomPublisher` / `MomGatewayWindow`):** Servidor gRPC que recebe os alertas do Espião e os publica em formato JSON na *Topic Exchange* (`suspicious_alerts_topic`) do RabbitMQ.
4. **MOM (`RabbitMQ`):** Broker de mensageria responsável pelo roteamento *Publish/Subscribe* das notificações (pode ser executado localmente ou em máquina remota).
5. **Mediador (`MomSubscriber` / `MediatorWindow`):** Inscreve-se no tópico do RabbitMQ utilizando uma fila exclusiva e temporária (`alerts.#`) e exibe os alertas suspeitos em tempo real na interface.

---

## Tecnologias Utilizadas

* **Java 21**
* **Sockets TCP (`java.net`)** — Comunicação do chat entre usuários e o Espião
* **gRPC + Protocol Buffers (`io.grpc`)** — Comunicação RPC entre o Espião e o MOM Gateway
* **RabbitMQ + `amqp-client`** — Middleware Orientado a Mensagens (padrão *Publish/Subscribe*)
* **JavaFX 21** — Interface gráfica (Launcher, Chat, Espião, MOM Gateway e Mediador)
* **Gson** — Serialização/deserialização JSON das mensagens no MOM
* **Maven (`maven-shade-plugin`)** — Geração de `.jar` executável único (*fat JAR*)
* **Docker Compose** — Provisionamento do RabbitMQ

---

## Estrutura do Projeto

```text
chat-monitor/
├── docker-compose.yml
├── pom.xml
└── src/main/
    ├── proto/
    │   └── monitor.proto         # Contrato gRPC (MonitorService)
    └── java/com/clrs/monitor/
        ├── AppLauncher.java      # Ponto de entrada do .jar executável
        ├── MainMenuApp.java      # Menu principal para abrir os módulos
        ├── grpc/                 # Servidor gRPC (Gateway) e Cliente gRPC (Espião)
        ├── mom/                  # Publisher, Subscriber e AlertPayload (RabbitMQ)
        ├── socket/               # Servidor Socket (Espião) e Cliente Socket (Chat)
        └── ui/                   # Telas JavaFX (Gateway, Espião, Chat e Mediador)
```

---

## Pré-requisitos

* **JDK 21** instalado
* **Maven 3.9+** instalado
* **Docker** e **Docker Compose** instalados

---

## Como Executar

### 1. Subir o RabbitMQ

Na raiz do projeto, inicie o container do broker:

```bash
docker compose up -d
```

* Painel de gerenciamento web: `http://localhost:15672` (usuário: `admin` / senha: `admin`)
* Porta AMQP: `5672`

### 2. Compilar e gerar o `.jar` executável

```bash
mvn clean package
```

### 3. Executar a aplicação

```bash
java -jar target/chat-monitor-1.0.0.jar
```

### 4. Ordem de inicialização no Launcher

Na janela principal do sistema, abra e inicie os módulos nesta ordem:

1. **MOM Gateway:** Clique em *Iniciar Gateway* (porta gRPC padrão `50051`).
2. **Mediador:** Clique em *Assinar Tópico* para se inscrever no RabbitMQ.
3. **Espião:** Cadastre ou ajuste as palavras suspeitas e clique em *Iniciar Espião* (porta Socket padrão `12345`).
4. **Usuários do Chat:** Abra duas ou mais janelas de usuário, clique em *Conectar* e troque mensagens.

Sempre que uma mensagem contiver uma palavra suspeita cadastrada no Espião, o alerta será enviado via gRPC ao MOM Gateway, publicado no tópico do RabbitMQ e exibido imediatamente na tabela do Mediador.

---

## Execução em Máquinas Remotas

Todos os campos de endereço (`host` e `porta`) são editáveis diretamente nas interfaces do **MOM Gateway**, **Mediador**, **Espião** e **Usuários**. Para rodar o RabbitMQ ou o MOM Gateway em outra máquina da rede, basta substituir `localhost` pelo IP da máquina correspondente antes de iniciar cada módulo.