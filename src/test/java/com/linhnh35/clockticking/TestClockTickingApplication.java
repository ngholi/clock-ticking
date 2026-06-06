package com.linhnh35.clockticking;

import org.springframework.boot.SpringApplication;

public class TestClockTickingApplication {

    public static void main(String[] args) {
        SpringApplication.from(ClockTickingApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
