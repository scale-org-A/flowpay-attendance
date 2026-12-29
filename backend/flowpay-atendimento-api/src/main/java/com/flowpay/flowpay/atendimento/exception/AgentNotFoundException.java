package com.flowpay.flowpay.atendimento.exception;

public class AgentNotFoundException extends RuntimeException {

    public AgentNotFoundException(Long id) {
        super("Agent with id %d was not found".formatted(id));
    }
}
