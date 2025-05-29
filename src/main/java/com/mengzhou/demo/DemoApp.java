package com.mengzhou.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApp {
     public static void main(String[] args) {
        var context =  SpringApplication.run(DemoApp.class, args);
         context.getBean(MyService.class).doWork();
     }
}
