package com.promanage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public class ExampleTest {

    @Test
    void shouldAddTowNumbers() {
        int firstNumber = 5;
        int secondNumber = 10;

        int result = firstNumber + secondNumber;

        assertEquals(15, result);
    }
}
