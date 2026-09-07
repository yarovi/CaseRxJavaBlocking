package org.example.runner;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AppV3 {
    public static void main(String[] args) {
        log.debug("1 - Soy DEBUG");
        log.info("2 - Soy INFO");
        log.warn("3 - Soy WARN");
        log.error("4 - Soy ERROR");
    }
}
