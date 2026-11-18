package com.beautysalon;

import com.beautysalon.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BeautySalonApplicationTests {

    @Test
    void contextLoads() {
    }
    @Mock
    PaymentRepository paymentRepository;

}
