package com.john.project.test.common.lumen;

import cn.hutool.core.util.NumberUtil;
import com.john.project.model.LumenContextCoreModel;
import com.john.project.test.common.BaseTest.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LumenExchangeLimitedLossTest extends BaseTest {

    private LumenContextCoreModel lumenContext;
    private BigDecimal investment = BigDecimal.ZERO;
    private BigDecimal income = BigDecimal.ZERO;
    private BigDecimal investmentAmount = new BigDecimal("10000");
    private BigDecimal incomeAmount = new BigDecimal("1");
    private BigDecimal lossFirst = BigDecimal.ZERO;

    @Test
    public void test() {
        for (var i = 1000; i > 0; i--) {
            var usdCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getJapan(), investmentAmount);
            if (NumberUtil.isGreater(usdCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getJapan(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
            var japanCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getUsd(), investmentAmount);
            if (NumberUtil.isGreater(japanCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getUsd(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
        }
        this.investmentAmount = new BigDecimal("1000");
        for (var i = 1000; i > 0; i--) {
            var usdCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getJapan(), investmentAmount);
            if (NumberUtil.isGreater(usdCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getJapan(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
            var japanCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getUsd(), investmentAmount);
            if (NumberUtil.isGreater(japanCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getUsd(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
        }
        this.investmentAmount = new BigDecimal("100");
        for (var i = 1000 * 5; i > 0; i--) {
            var usdCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getJapan(), investmentAmount);
            if (NumberUtil.isGreater(usdCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getJapan(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
            var japanCurrencyBalance = new LumenContextCoreModel(lumenContext)
                    .exchange(lumenContext.getUsd(), investmentAmount);
            if (NumberUtil.isGreater(japanCurrencyBalance, incomeAmount)) {
                investment = investment.add(investmentAmount);
                income = income.add(this.lumenContext.exchange(lumenContext.getUsd(), investmentAmount));
                this.lumenContext = new LumenContextCoreModel(lumenContext);
            }
        }
        var loss = income.subtract(investment);
        assertTrue(NumberUtil.equals(lossFirst, new BigDecimal("-9090.909091")));
        assertTrue(NumberUtil.equals(loss, new BigDecimal("-0.207236")));
    }

    @BeforeEach
    public void beforeEach() {
        this.lumenContext = new LumenContextCoreModel();
        this.lumenContext.injectPair(new BigDecimal(1000 * 1000), new BigDecimal(1000 * 1000));
        var japanCurrencyBalance = new BigDecimal(1000 * 100);
        var usdCurrencyBalance = this.lumenContext.exchange(lumenContext.getJapan(), japanCurrencyBalance);
        investment = investment.add(japanCurrencyBalance);
        income = income.add(usdCurrencyBalance);
        this.lossFirst = income.subtract(investment);
    }

}
