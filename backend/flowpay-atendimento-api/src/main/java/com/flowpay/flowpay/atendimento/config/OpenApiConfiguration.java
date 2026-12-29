package com.flowpay.flowpay.atendimento.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI flowPayOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FlowPay Attendance API")
                        .description("API REST para distribuição e monitoramento de atendimentos da FlowPay")
                        .version("1.0.0"));
    }
}
