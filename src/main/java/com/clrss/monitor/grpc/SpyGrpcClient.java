package com.clrss.monitor.grpc;

import com.clrss.monitor.grpc.proto.AlertResponse;
import com.clrss.monitor.grpc.proto.MonitorServiceGrpc;
import com.clrss.monitor.grpc.proto.SuspiciousAlertRequest;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class SpyGrpcClient implements AutoCloseable {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ManagedChannel channel;
    private final MonitorServiceGrpc.MonitorServiceBlockingStub blockingStub;

    public SpyGrpcClient(String host, int port) {
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        this.blockingStub = MonitorServiceGrpc.newBlockingStub(channel);
    }

    public AlertResponse reportAlert(String sender, String message, List<String> matchedWords) {
        SuspiciousAlertRequest request = SuspiciousAlertRequest.newBuilder()
                .setSender(sender)
                .setMessage(message)
                .addAllMatchedWords(matchedWords)
                .setTimestamp(LocalDateTime.now().format(FORMATTER))
                .build();

        return blockingStub.reportSuspiciousMessage(request);
    }

    @Override
    public void close() {
        channel.shutdown();
        try {
            channel.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
