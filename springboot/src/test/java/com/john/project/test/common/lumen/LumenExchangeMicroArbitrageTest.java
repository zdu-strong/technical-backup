package com.john.project.test.common.lumen;

import cn.hutool.core.util.NumberUtil;
import com.john.project.model.LumenContextCoreModel;
import com.john.project.test.common.BaseTest.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LumenExchangeMicroArbitrageTest extends BaseTest {

    private LumenContextCoreModel lumenContext;

    @Test
    public void test() {
        var income = BigDecimal.ZERO;
        for (var i = 1000 * 10; i > 0; i--) {
            income = income.add(this.lumenContext.exchange(lumenContext.getUsd(), new BigDecimal("1")));
            this.lumenContext = new LumenContextCoreModel(this.lumenContext);
        }
        var ratio = income.divide(new BigDecimal(1000), 6, RoundingMode.FLOOR);
        assertTrue(NumberUtil.equals(income, new BigDecimal("430.690410")));
        assertTrue(NumberUtil.equals(ratio, new BigDecimal("0.430690")));
    }

    @BeforeEach
    public void beforeEach() {
        this.lumenContext = new LumenContextCoreModel();
        this.lumenContext.injectPair(new BigDecimal(1000), new BigDecimal(1000));
    }

}
