package com.flowpay.flowpay.atendimento.controller;

import com.flowpay.flowpay.atendimento.dto.agent.AgentResponse;
import com.flowpay.flowpay.atendimento.dto.agent.CreateAgentRequest;
import com.flowpay.flowpay.atendimento.dto.agent.UpdateAgentStatusRequest;
import com.flowpay.flowpay.atendimento.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/agents")
@Tag(name = "Agents", description = "Operations for FlowPay service agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping
    @Operation(summary = "Create an agent")
    public ResponseEntity<AgentResponse> create(@Valid @RequestBody CreateAgentRequest request) {
        AgentResponse response = agentService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "List all agents")
    public ResponseEntity<List<AgentResponse>> findAll() {
        return ResponseEntity.ok(agentService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Find an agent by id")
    public ResponseEntity<AgentResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.findById(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate an agent")
    public ResponseEntity<AgentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAgentStatusRequest request
    ) {
        return ResponseEntity.ok(agentService.updateStatus(id, request));
    }
}
