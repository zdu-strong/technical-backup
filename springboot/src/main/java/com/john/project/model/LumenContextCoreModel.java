package com.john.project.model;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.john.project.common.uuid.UUIDUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.SneakyThrows;
import lombok.experimental.Accessors;
import org.jinq.orm.stream.JinqStream;
import org.jinq.tuples.Pair;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
@Accessors(chain = true)
public class LumenContextCoreModel {

    private List<LumenCcuBalanceModel> ccuBalanceList;

    private LumenCurrencyModel usd;
    private LumenCurrencyModel japan;

    public BigDecimal injectPair(BigDecimal sourceUsdCurrencyBalanceForInput, BigDecimal targetJapanCurrencyBalanceForInput) {
        var lumenCcuBalanceModel = getCcuBalanceBeGenerate(usd, sourceUsdCurrencyBalanceForInput, japan, targetJapanCurrencyBalanceForInput);

        this.addCcuToList(lumenCcuBalanceModel);

        var obtainCcuBalance = lumenCcuBalanceModel.getUsdCcuBalance().add(lumenCcuBalanceModel.getJapanCcuBalance());
        return obtainCcuBalance;
    }

    @SneakyThrows
    public LumenCcuBalanceModel withdrawalPair(BigDecimal ccuBalance) {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        var usdCurrencyBalance = getUsdCurrencyBalance();
        var japanCurrencyBalance = getJapanCurrencyBalance();
        var totalCcuBalance = getTotalCcuBalance();

        checkLumenCcuBalance();
        checkCcuBalanceGreaterThanOrEqualZero(ccuBalance);

        var obtainUsdCurrencyBalance = usdCurrencyBalance.multiply(ccuBalance).divide(totalCcuBalance, 6, RoundingMode.FLOOR);
        var obtainJapanCurrencyBalance = japanCurrencyBalance.multiply(ccuBalance).divide(totalCcuBalance, 6, RoundingMode.FLOOR);

        var lumenCcuBalanceModel = this.getLumenCcuBalanceModel(usd, obtainUsdCurrencyBalance.negate(), japan, obtainJapanCurrencyBalance.negate(), ccuBalance.negate());
        this.addCcuToList(lumenCcuBalanceModel);

        var obtainLumenCcuBalance = new LumenCcuBalanceModel()
                .setId(uuidUtil.v4())
                .setUsdCurrencyBalance(obtainUsdCurrencyBalance)
                .setJapanCurrencyBalance(obtainJapanCurrencyBalance)
                .setUsdCcuBalance(lumenCcuBalanceModel.getUsdCcuBalance())
                .setJapanCcuBalance(lumenCcuBalanceModel.getJapanCcuBalance());
        return obtainLumenCcuBalance;
    }

    public BigDecimal exchange(LumenCurrencyModel sourceCurrency, BigDecimal sourceCurrencyBalanceForExchange) {
        var obtainSourceCcuBalance = this.inject(sourceCurrency, sourceCurrencyBalanceForExchange);
        var targetCurrency = getTargetCurrency(sourceCurrency);
        return this.withdrawal(targetCurrency, obtainSourceCcuBalance);
    }

    public BigDecimal inject(LumenCurrencyModel sourceCurrency, BigDecimal sourceCurrencyBalanceForInject) {
        var sourceUsdCurrencyBalanceForInput = ObjectUtil.equals(usd.getId(), sourceCurrency.getId()) ? sourceCurrencyBalanceForInject : BigDecimal.ZERO;
        var targetJapanCurrencyBalanceForInput = ObjectUtil.equals(usd.getId(), sourceCurrency.getId()) ? BigDecimal.ZERO : sourceCurrencyBalanceForInject;
        return injectPair(sourceUsdCurrencyBalanceForInput, targetJapanCurrencyBalanceForInput);
    }

    public BigDecimal withdrawal(LumenCurrencyModel targetCurrency, BigDecimal ccuBalance) {
        var sourceCurrency = getTargetCurrency(targetCurrency);
        var totalCcuBalance = getTotalCcuBalance();
        var targetCurrencyBalance = ObjectUtil.equals(usd.getId(), targetCurrency.getId()) ? getUsdCurrencyBalance() : getJapanCurrencyBalance();

        checkLumenCcuBalance();
        checkCcuBalanceGreaterThanOrEqualZero(ccuBalance);

        if (NumberUtil.equals(ccuBalance, BigDecimal.ZERO)) {
            return BigDecimal.ZERO;
        }

        var obtainTargetCurrencyBalanceFirst = targetCurrencyBalance.multiply(ccuBalance).divide(ccuBalance.add(totalCcuBalance.divide(BigDecimal.TWO, 6, RoundingMode.FLOOR)), 6, RoundingMode.FLOOR);
        var obtainTargetCurrencyBalanceSecond = targetCurrencyBalance.multiply(ccuBalance).multiply(BigDecimal.TWO).divide(ccuBalance.add(totalCcuBalance), 6, RoundingMode.FLOOR);
        var obtainTargetCurrencyBalance = obtainTargetCurrencyBalanceFirst.max(obtainTargetCurrencyBalanceSecond);

        var lumenCcuBalanceModel = this.getLumenCcuBalanceModel(sourceCurrency, BigDecimal.ZERO, targetCurrency, obtainTargetCurrencyBalance.negate(), ccuBalance.negate());
        this.addCcuToList(lumenCcuBalanceModel);

        return obtainTargetCurrencyBalance;
    }

    public BigDecimal getUsdCurrencyBalance() {
        var balance = this.combineBalance();
        return balance.getUsdCurrencyBalance();
    }

    public BigDecimal getJapanCurrencyBalance() {
        var balance = this.combineBalance();
        return balance.getJapanCurrencyBalance();
    }

    public BigDecimal getTotalCcuBalance() {
        var balance = this.combineBalance();
        return balance.getUsdCcuBalance().add(balance.getJapanCcuBalance());
    }

    public BigDecimal getUsdCcuBalance() {
        var balance = this.combineBalance();
        return balance.getUsdCcuBalance();
    }

    public BigDecimal getJapanCcuBalance() {
        var balance = this.combineBalance();
        return balance.getJapanCcuBalance();
    }

    private LumenCcuBalanceModel getCcuBalanceBeGenerate(LumenCurrencyModel sourceCurrency, BigDecimal sourceCurrencyBalanceForInput, LumenCurrencyModel targetCurrency, BigDecimal targetCurrencyBalanceForInput) {
        var sourceCurrencyBalance = getCurrencyBalance(sourceCurrency);
        var targetCurrencyBalance = getCurrencyBalance(targetCurrency);
        var sourceCcuBalance = getCcuBalance(sourceCurrency);
        var targetCcuBalance = getCcuBalance(targetCurrency);
        var totalCcuBalance = getTotalCcuBalance();
        var obtainSourceCcuBalance = BigDecimal.ZERO;
        var obtainTargetCcuBalance = BigDecimal.ZERO;

        checkLumenCcuBalance();
        checkSourceCurrencyBalanceGreaterOrEqualZero(sourceCurrencyBalanceForInput);
        checkSourceCurrencyBalanceGreaterOrEqualZero(targetCurrencyBalanceForInput);

        if (hasCcuBalanceEqualsToZero()) {
            return getLumenCcuBalanceModel(sourceCurrency, sourceCurrencyBalanceForInput, targetCurrency, targetCurrencyBalanceForInput, sourceCurrencyBalanceForInput.min(targetCurrencyBalanceForInput).multiply(BigDecimal.TWO));
        }

        // Convert currency to CCU
        var obtainSourceCcuBalanceFirst = sourceCurrencyBalanceForInput
                .multiply(totalCcuBalance)
                .divide(sourceCurrencyBalance.multiply(BigDecimal.TWO), 6, RoundingMode.FLOOR);
        var obtainTargetCcuBalanceFirst = targetCurrencyBalanceForInput
                .multiply(totalCcuBalance)
                .divide(targetCurrencyBalance.multiply(BigDecimal.TWO), 6, RoundingMode.FLOOR);

        if (NumberUtil.isLess(obtainTargetCcuBalanceFirst, obtainSourceCcuBalanceFirst)) {
            return getCcuBalanceBeGenerate(targetCurrency, targetCurrencyBalanceForInput, sourceCurrency, sourceCurrencyBalanceForInput);
        }

        if (NumberUtil.equals(obtainTargetCcuBalanceFirst, BigDecimal.ZERO)) {
            return getLumenCcuBalanceModel(sourceCurrency, sourceCurrencyBalanceForInput, targetCurrency, targetCurrencyBalanceForInput, BigDecimal.ZERO);
        }

        // Pairwise injection of equal amounts of CCU
        var obtainCcuBalanceEachSide = obtainSourceCcuBalanceFirst.min(obtainTargetCcuBalanceFirst);
        obtainSourceCcuBalance = obtainSourceCcuBalance.add(obtainCcuBalanceEachSide);
        obtainTargetCcuBalance = obtainTargetCcuBalance.add(obtainCcuBalanceEachSide);

        // Calculate CCU exceeding the pairwise ratio
        var obtainTargetCcuBalanceSecond = obtainTargetCcuBalanceFirst.subtract(obtainCcuBalanceEachSide);

        // Calculate the portion of CCU that is ready for immediate use.
        if (NumberUtil.isGreater(obtainTargetCcuBalanceSecond, BigDecimal.ZERO)) {
            var ccuBalanceOfBase = targetCcuBalance.add(obtainTargetCcuBalance);
            var totalCcuBalanceSecond = totalCcuBalance
                    .add(obtainSourceCcuBalance)
                    .add(obtainTargetCcuBalance);
            var surplusCcuBalance = ccuBalanceOfBase.multiply(new BigDecimal(3))
                    .subtract(totalCcuBalanceSecond)
                    .max(BigDecimal.ZERO);
            var targetCurrencyBalanceForInputSecond = targetCurrencyBalanceForInput
                    .multiply(obtainTargetCcuBalanceSecond)
                    .divide(obtainTargetCcuBalanceFirst, 6, RoundingMode.FLOOR);
            var obtainTargetCcuBalanceThird = targetCurrencyBalanceForInputSecond
                    .multiply(targetCcuBalance.add(obtainTargetCcuBalance))
                    .divide(targetCurrencyBalance.add(targetCurrencyBalanceForInput).subtract(targetCurrencyBalanceForInputSecond), 6, RoundingMode.FLOOR);
            var obtainTargetCcuBalanceFourth = surplusCcuBalance
                    .multiply(obtainTargetCcuBalanceThird)
                    .divide(surplusCcuBalance
                            .add(obtainTargetCcuBalanceThird), 6, RoundingMode.FLOOR);
            obtainTargetCcuBalance = obtainTargetCcuBalance.add(obtainTargetCcuBalanceFourth);
        }

        return getLumenCcuBalanceModel(sourceCurrency, sourceCurrencyBalanceForInput, targetCurrency, targetCurrencyBalanceForInput, obtainSourceCcuBalance, obtainTargetCcuBalance);
    }

    private LumenCcuBalanceModel getLumenCcuBalanceModel(LumenCurrencyModel sourceCurrency, BigDecimal sourceCurrencyBalanceForInput, LumenCurrencyModel targetCurrency, BigDecimal targetCurrencyBalanceForInput, BigDecimal obtainCcuBalance) {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        var isUsdOfSourceFirstCurrency = ObjectUtil.equals(usd.getId(), sourceCurrency.getId());

        var sourceCcuBalance = getCcuBalance(sourceCurrency);
        var targetCcuBalance = getCcuBalance(targetCurrency);
        var totalCcuBalance = getTotalCcuBalance();

        var obtainSourceCcuBalance = BigDecimal.ZERO;
        var obtainTargetCcuBalance = BigDecimal.ZERO;
        if (!NumberUtil.equals(obtainCcuBalance, BigDecimal.ZERO)) {
            if (NumberUtil.equals(totalCcuBalance, BigDecimal.ZERO)) {
                obtainSourceCcuBalance = obtainCcuBalance.divide(BigDecimal.TWO, 6, RoundingMode.FLOOR);
                obtainTargetCcuBalance = obtainCcuBalance.subtract(obtainSourceCcuBalance);
            } else if (NumberUtil.isLess(sourceCcuBalance, targetCcuBalance)) {
                obtainSourceCcuBalance = obtainCcuBalance.multiply(sourceCcuBalance).divide(totalCcuBalance, 6, RoundingMode.FLOOR);
                obtainTargetCcuBalance = obtainCcuBalance.subtract(obtainSourceCcuBalance);
            } else {
                obtainTargetCcuBalance = obtainCcuBalance.multiply(targetCcuBalance).divide(totalCcuBalance, 6, RoundingMode.FLOOR);
                obtainSourceCcuBalance = obtainCcuBalance.subtract(obtainTargetCcuBalance);
            }
        }

        return new LumenCcuBalanceModel()
                .setId(uuidUtil.v4())
                .setUsdCurrencyBalance(isUsdOfSourceFirstCurrency ? sourceCurrencyBalanceForInput : targetCurrencyBalanceForInput)
                .setJapanCurrencyBalance(isUsdOfSourceFirstCurrency ? targetCurrencyBalanceForInput : sourceCurrencyBalanceForInput)
                .setUsdCcuBalance(isUsdOfSourceFirstCurrency ? obtainSourceCcuBalance : obtainTargetCcuBalance)
                .setJapanCcuBalance(isUsdOfSourceFirstCurrency ? obtainTargetCcuBalance : obtainSourceCcuBalance);
    }

    private LumenCcuBalanceModel getLumenCcuBalanceModel(LumenCurrencyModel sourceCurrency, BigDecimal sourceCurrencyBalanceForInput, LumenCurrencyModel targetCurrency, BigDecimal targetCurrencyBalanceForInput, BigDecimal obtainSourceCcuBalance, BigDecimal obtainTargetCcuBalance) {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        var isUsdOfSourceFirstCurrency = ObjectUtil.equals(usd.getId(), sourceCurrency.getId());
        checkSourceCcuBalanceGreaterOrEqualZero(obtainSourceCcuBalance);
        checkSourceCcuBalanceGreaterOrEqualZero(obtainTargetCcuBalance);
        return new LumenCcuBalanceModel()
                .setId(uuidUtil.v4())
                .setUsdCurrencyBalance(isUsdOfSourceFirstCurrency ? sourceCurrencyBalanceForInput : targetCurrencyBalanceForInput)
                .setJapanCurrencyBalance(isUsdOfSourceFirstCurrency ? targetCurrencyBalanceForInput : sourceCurrencyBalanceForInput)
                .setUsdCcuBalance(isUsdOfSourceFirstCurrency ? obtainSourceCcuBalance : obtainTargetCcuBalance)
                .setJapanCcuBalance(isUsdOfSourceFirstCurrency ? obtainTargetCcuBalance : obtainSourceCcuBalance);
    }

    private void addCcuToList(LumenCcuBalanceModel lumenCcuBalanceModel) {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        var isNegativeCcuBalance = NumberUtil.isLess(lumenCcuBalanceModel.getUsdCcuBalance(), BigDecimal.ZERO)
                || NumberUtil.isLess(lumenCcuBalanceModel.getJapanCcuBalance(), BigDecimal.ZERO);

        ccuBalanceList.add(new LumenCcuBalanceModel()
                .setId(uuidUtil.v4())
                .setUsdCurrencyBalance(lumenCcuBalanceModel.getUsdCurrencyBalance())
                .setJapanCurrencyBalance(lumenCcuBalanceModel.getJapanCurrencyBalance())
                .setUsdCcuBalance(isNegativeCcuBalance ? lumenCcuBalanceModel.getUsdCcuBalance() : lumenCcuBalanceModel.getJapanCcuBalance())
                .setJapanCcuBalance(isNegativeCcuBalance ? lumenCcuBalanceModel.getJapanCcuBalance() : lumenCcuBalanceModel.getUsdCcuBalance())
        );
        checkLumenCcuBalance();
    }

    private LumenCurrencyModel getTargetCurrency(LumenCurrencyModel sourceCurrency) {
        var targetCurrency = JinqStream.from(
                        List.of(
                                usd,
                                japan
                        )
                )
                .where(s -> ObjectUtil.notEqual(sourceCurrency.getId(), s.getId()))
                .getOnlyValue();
        return targetCurrency;
    }

    private BigDecimal getCurrencyBalance(LumenCurrencyModel lumenCurrencyModel) {
        if (ObjectUtil.equals(usd.getId(), lumenCurrencyModel.getId())) {
            return getUsdCurrencyBalance();
        } else {
            return getJapanCurrencyBalance();
        }
    }

    private BigDecimal getCcuBalance(LumenCurrencyModel lumenCurrencyModel) {
        if (ObjectUtil.equals(usd.getId(), lumenCurrencyModel.getId())) {
            return getUsdCcuBalance();
        } else {
            return getJapanCcuBalance();
        }
    }

    private LumenCcuBalanceModel combineBalance() {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        var balance = new LumenCcuBalanceModel()
                .setId(uuidUtil.v4())
                .setUsdCurrencyBalance(Optional.ofNullable(JinqStream.from(ccuBalanceList).sumBigDecimal(s -> s.getUsdCurrencyBalance())).orElse(BigDecimal.ZERO))
                .setJapanCurrencyBalance(Optional.ofNullable(JinqStream.from(ccuBalanceList).sumBigDecimal(s -> s.getJapanCurrencyBalance())).orElse(BigDecimal.ZERO))
                .setUsdCcuBalance(Optional.ofNullable(JinqStream.from(ccuBalanceList).sumBigDecimal(s -> s.getUsdCcuBalance())).orElse(BigDecimal.ZERO))
                .setJapanCcuBalance(Optional.ofNullable(JinqStream.from(ccuBalanceList).sumBigDecimal(s -> s.getJapanCcuBalance())).orElse(BigDecimal.ZERO));
        return balance;
    }

    private void checkCcuBalanceGreaterThanOrEqualZero(BigDecimal withdrawalCcuBalance) {
        if (NumberUtil.isLess(withdrawalCcuBalance, BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
        if (NumberUtil.isLess(getTotalCcuBalance(), withdrawalCcuBalance)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
    }

    private void checkSourceCurrencyBalanceGreaterOrEqualZero(BigDecimal sourceCurrencyBalance) {
        if (NumberUtil.isLess(sourceCurrencyBalance, BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
    }

    private void checkSourceCcuBalanceGreaterOrEqualZero(BigDecimal sourceCcuBalance) {
        if (NumberUtil.isLess(sourceCcuBalance, BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
    }

    private boolean hasCcuBalanceEqualsToZero() {
        this.checkBalanceGreaterThanOrEqualToZero();
        if (NumberUtil.isGreater(getUsdCurrencyBalance().add(getJapanCurrencyBalance()).add(getTotalCcuBalance()), BigDecimal.ZERO)) {
            this.checkBalanceGreaterThanZero();
            return false;
        } else {
            return true;
        }
    }

    private void checkBalanceGreaterThanOrEqualToZero() {
        if (NumberUtil.isLess(getUsdCurrencyBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
        if (NumberUtil.isLess(getJapanCurrencyBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
        if (NumberUtil.isLess(getUsdCcuBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
        if (NumberUtil.isLess(getJapanCcuBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance cannot less than 0");
        }
    }

    private void checkBalanceGreaterThanZero() {
        if (NumberUtil.isLessOrEqual(getUsdCurrencyBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
        if (NumberUtil.isLessOrEqual(getJapanCurrencyBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
        if (NumberUtil.isLessOrEqual(getUsdCcuBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
        if (NumberUtil.isLessOrEqual(getJapanCcuBalance(), BigDecimal.ZERO)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "balance must greater than 0");
        }
    }

    private void checkLumenCcuBalance() {
        hasCcuBalanceEqualsToZero();
    }

    public LumenContextCoreModel() {
        var uuidUtil = SpringUtil.getBean(UUIDUtil.class);
        usd = new LumenCurrencyModel()
                .setId(uuidUtil.v4())
                .setName("USD");
        japan = new LumenCurrencyModel()
                .setId(uuidUtil.v4())
                .setName("JAPAN");
        this.ccuBalanceList = new ArrayList<>();
    }

}
