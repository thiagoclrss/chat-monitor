package com.clrss.monitor.grpc;

import com.clrss.monitor.grpc.proto.AlertResponse;
import com.clrss.monitor.grpc.proto.MonitorServiceGrpc;
import com.clrss.monitor.grpc.proto.SuspiciousAlertRequest;
import com.clrss.monitor.mom.AlertPayload;
import com.clrss.monitor.mom.MomPublisher;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.stub.StreamObserver;

import java.io.IOException;
import java.util.function.Consumer;

public class MomGrpcServer implements AutoCloseable {

    private final Server server;
    private final MomPublisher publisher;

    public MomGrpcServer(int grpcPort, MomPublisher publisher, Consumer<String> onLog) {
        this.publisher = publisher;
        this.server = ServerBuilder.forPort(grpcPort)
                .addService(new MonitorServiceImpl(publisher, onLog))
                .build();
    }

    public void start() throws IOException {
        server.start();
    }

    @Override
    public void close() throws Exception {
        if (server != null) {
            server.shutdownNow();
        }
        if (publisher != null) {
            publisher.close();
        }
    }

    private static class MonitorServiceImpl extends MonitorServiceGrpc.MonitorServiceImplBase {
        private final MomPublisher publisher;
        private final Consumer<String> onLog;

        MonitorServiceImpl(MomPublisher publisher, Consumer<String> onLog) {
            this.publisher = publisher;
            this.onLog = onLog;
        }

        @Override
        public void reportSuspiciousMessage(SuspiciousAlertRequest request, StreamObserver<AlertResponse> responseObserver) {
            try {
                AlertPayload payload = new AlertPayload(
                        request.getSender(),
                        request.getMessage(),
                        request.getMatchedWordsList(),
                        request.getTimestamp()
                );

                publisher.publish(payload);

                if (onLog != null) {
                    onLog.accept("RPC recebido de [" + request.getSender() + "] -> Publicado no tópico: " + request.getMatchedWordsList());
                }

                AlertResponse response = AlertResponse.newBuilder()
                        .setSuccess(true)
                        .setStatusMessage("Alerta publicado no tópico com sucesso.")
                        .build();

                responseObserver.onNext(response);
                responseObserver.onCompleted();
            } catch (Exception e) {
                AlertResponse response = AlertResponse.newBuilder()
                        .setSuccess(false)
                        .setStatusMessage("Erro ao publicar no MOM: " + e.getMessage())
                        .build();
                responseObserver.onNext(response);
                responseObserver.onCompleted();
            }
        }
    }
}