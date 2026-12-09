package com.productmarket;

import com.productmarket.server.DirectApiServer;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ProductMarketApplication {
    public static void main(String[] args) {
        try {
            DirectApiServer.main(args);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
