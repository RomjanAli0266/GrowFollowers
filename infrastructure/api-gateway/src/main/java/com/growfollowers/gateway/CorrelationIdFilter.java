
package com.growfollowers.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    private static final Logger logger =
            LoggerFactory.getLogger(CorrelationIdFilter.class);

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        String correlationId = exchange.getRequest()
                .getHeaders()
                .getFirst(CORRELATION_ID_HEADER);

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        final String requestCorrelationId = correlationId;

        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(request -> request.headers(headers ->
                        headers.set(CORRELATION_ID_HEADER, requestCorrelationId)
                ))
                .build();

        modifiedExchange.getResponse().getHeaders()
                .set(CORRELATION_ID_HEADER, requestCorrelationId);

        logger.info(
                "Incoming request: method={}, path={}, correlationId={}",
                modifiedExchange.getRequest().getMethod(),
                modifiedExchange.getRequest().getURI().getPath(),
                requestCorrelationId
        );

        return chain.filter(modifiedExchange)
                .doFinally(signal ->
                        logger.info(
                                "Request completed: correlationId={}, signal={}",
                                requestCorrelationId,
                                signal
                        )
                );
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
