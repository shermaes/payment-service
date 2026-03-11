package com.selimhorri.app;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import java.util.Map;
import java.util.List;
import com.selimhorri.app.service.PaymentService;
import com.selimhorri.app.dto.PaymentDto;
import com.selimhorri.app.dto.OrderDto;
import com.selimhorri.app.domain.PaymentStatus;
import com.fasterxml.jackson.databind.ObjectMapper;

public class StreamLambdaHandler implements RequestHandler<Map<String, Object>, Void> {
    private static ApplicationContext appCtx;

    private static ApplicationContext getAppContext() {
        if (appCtx == null) {
            appCtx = SpringApplication.run(PaymentServiceApplication.class, new String[0]);
        }
        return appCtx;
    }

    @Override
    public Void handleRequest(Map<String, Object> event, Context context) {
        ApplicationContext ctx = getAppContext();
        PaymentService paymentService = ctx.getBean(PaymentService.class);
        ObjectMapper objectMapper = ctx.getBean(ObjectMapper.class);
        
        List<Map<String, Object>> records = (List<Map<String, Object>>) event.get("Records");
        if (records != null) {
            for (Map<String, Object> record : records) {
                String body = (String) record.get("body");
                try {
                    String payload = body;
                    Map<String, Object> envelope = objectMapper.readValue(body, Map.class);
                    if ("Notification".equals(envelope.get("Type")) && envelope.containsKey("Message")) {
                        payload = (String) envelope.get("Message");
                    }
                    
                    System.out.println("Processing Payment Event: " + payload);
                    
                    Map<String, Object> orderMap = objectMapper.readValue(payload, Map.class);
                    Object orderIdObj = orderMap.get("orderId");
                    Integer orderId = null;
                    if (orderIdObj instanceof Integer) {
                        orderId = (Integer) orderIdObj;
                    } else if (orderIdObj instanceof String) {
                        try {
                            orderId = Integer.parseInt(((String) orderIdObj).replaceAll("[^0-9]", ""));
                        } catch (NumberFormatException e) {
                            orderId = 0;
                        }
                    } else {
                        orderId = 0;
                    }
                    
                    OrderDto mockOrder = new OrderDto();
                    mockOrder.setOrderId(orderId);
                    
                    PaymentDto payment = new PaymentDto();
                    payment.setOrderDto(mockOrder);
                    payment.setIsPayed(true);
                    payment.setPaymentStatus(PaymentStatus.IN_PROGRESS);
                    
                    paymentService.save(payment);
                    System.out.println("Payment saved for Order ID: " + orderId);
                    
                } catch (Exception e) {
                    System.err.println("Error processing record: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
        return null;
    }
}
