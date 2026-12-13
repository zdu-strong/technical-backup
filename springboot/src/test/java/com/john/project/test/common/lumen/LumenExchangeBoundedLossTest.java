package com.john.project.test.common.lumen;

import cn.hutool.core.util.NumberUtil;
import com.john.project.model.LumenContextCoreModel;
import com.john.project.test.common.BaseTest.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LumenExchangeBoundedLossTest extends BaseTest {

    private LumenContextCoreModel lumenContext;
    private BigDecimal investment = BigDecimal.ZERO;
    private BigDecimal income = BigDecimal.ZERO;
    private BigDecimal investmentAmount = new BigDecimal("100");
    private BigDecimal incomeAmount = new BigDecimal("1");

    @Test
    public void test() {
        for (var i = 100; i >= 0; i--) {
            var usdCurrencyBalance = this.objectMapper
                    .readValue(this.objectMapper.writeValueAsString(this.lumenContext), LumenContextCoreModel.class)
                    .exchange(lumenContext.getJapan(), investmentAmount);
            if (NumberUtil.isGreater(usdCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                var obtainUsdCurrencyBalance = this.lumenContext.exchange(lumenContext.getJapan(), investmentAmount);
                income = income.add(obtainUsdCurrencyBalance);
            }
            var japanCurrencyBalance = this.objectMapper
                    .readValue(this.objectMapper.writeValueAsString(this.lumenContext), LumenContextCoreModel.class)
                    .exchange(lumenContext.getUsd(), investmentAmount);
            if (NumberUtil.isGreater(japanCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                var obtainJapanCurrencyBalance = this.lumenContext.exchange(lumenContext.getUsd(), investmentAmount);
                income = income.add(obtainJapanCurrencyBalance);
            }
        }
        var loss = income.subtract(investment);
        assertTrue(NumberUtil.isGreater(loss, new BigDecimal("-1.238419")));
    }

    @BeforeEach
    public void beforeEach() {
        this.lumenContext = new LumenContextCoreModel();
        this.lumenContext.injectPair(new BigDecimal(1000 * 1000), new BigDecimal(1000 * 1000));
    }

}
