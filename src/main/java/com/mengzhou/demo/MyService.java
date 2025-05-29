package com.mengzhou.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MyService {

    private static final Logger logger = LoggerFactory.getLogger(MyService.class);

    public void doWork() {
        logger.info("Starting work...");
        try {
            // Your logic here
            logger.debug("Doing some detailed work step");
        } catch (Exception e) {
            logger.error("An error occurred: {}", e.getMessage(), e);
        }
        logger.info("Work finished.");
    }
}
