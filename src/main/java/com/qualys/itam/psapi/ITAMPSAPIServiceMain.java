package com.qualys.itam.psapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan("com.qualys.itam")
public class ITAMPSAPIServiceMain {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(ITAMPSAPIServiceMain.class, args);
        System.setProperty("es.set.netty.runtime.available.processors", "false");
    }
}