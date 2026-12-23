package com.Acrobot.ChestShop.Tests;

import com.Acrobot.Breeze.Utils.PriceUtil;
import com.Acrobot.ChestShop.Events.PreShopCreationEvent;
import com.Acrobot.ChestShop.Signs.ChestShopSign;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static com.Acrobot.ChestShop.Listeners.PreShopCreation.PriceChecker.onPreShopCreation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Created by Andrzej Pomirski (Acrobot)
 */
public class PriceCheckerTest {

    static String[] getPriceString(String prices) {
        return new String[]{null, null, prices, null};
    }

    @Test
    public void testLegalBuyPrice() {
        PreShopCreationEvent event = createEventFromString("B 1");
        assertEquals(BigDecimal.valueOf(1), PriceUtil.getExactBuyPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());

        event = createEventFromString("B 0.1");
        assertEquals(BigDecimal.valueOf(0.1), PriceUtil.getExactBuyPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());

        event = new PreShopCreationEvent(null, null, getPriceString("B FREE"));
        assertEquals(PriceUtil.FREE, PriceUtil.getExactBuyPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());
    }

    @Test
    public void testLegalBuyPriceWithMultipliers() {
        PreShopCreationEvent event = createEventFromString("B 1K");
        assertEquals(BigDecimal.valueOf(1000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("B 10M");
        assertEquals(BigDecimal.valueOf(10_000_000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("1K");
        assertEquals(BigDecimal.valueOf(1000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());
    }

    @Test
    public void testLegalSellPriceWithMultipliers() {
        PreShopCreationEvent event = createEventFromString("S 1K");
        assertEquals(BigDecimal.valueOf(1000), getExactSellPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("S 10M");
        assertEquals(BigDecimal.valueOf(10_000_000), getExactSellPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("1K S");
        assertEquals(BigDecimal.valueOf(1000), getExactSellPrice(event));
        assertFalse(event.isCancelled());
    }

    @Test
    public void testLegalSellPrice() {
        PreShopCreationEvent event = createEventFromString("S 1");
        assertEquals(BigDecimal.valueOf(1), PriceUtil.getExactSellPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());

        event = createEventFromString("S 0.1");
        assertEquals(BigDecimal.valueOf(0.1), PriceUtil.getExactSellPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());

        event = createEventFromString("S FREE");
        assertEquals(PriceUtil.FREE, PriceUtil.getExactSellPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "B 2:S 1",
            "2 B:S 1",
            "2 B:1 S"
    })
    public void testLegalBuyAndSellPrices(String priceLine) {
        PreShopCreationEvent event = createEventFromString(priceLine);
        assertEquals(BigDecimal.valueOf(1), PriceUtil.getExactSellPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertEquals(BigDecimal.valueOf(2), PriceUtil.getExactBuyPrice(ChestShopSign.getPrice(event.getSignLines())));
        assertFalse(event.isCancelled());
    }

    @Test
    public void testLegalBuyAndSellPricesWithMultipliers() {
        PreShopCreationEvent event = createEventFromString("B 2M:S 1K");
        assertEquals(BigDecimal.valueOf(1000), getExactSellPrice(event));
        assertEquals(BigDecimal.valueOf(2_000_000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("2K B:S 1M");
        assertEquals(BigDecimal.valueOf(1_000_000), getExactSellPrice(event));
        assertEquals(BigDecimal.valueOf(2000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());

        event = createEventFromString("2K B:1 S");
        assertEquals(BigDecimal.valueOf(1), getExactSellPrice(event));
        assertEquals(BigDecimal.valueOf(2000), getExactBuyPrice(event));
        assertFalse(event.isCancelled());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "1 B:S -1M",
            "S 1MK",
            "B -1K : S10K",
            "B1Z"
    })
    public void testIllegalBuyAndSellPricesWithMultipliers(String line) {
        assertTrue(createEventFromString(line).isCancelled());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "BS 1",
            "B 1S0",
            "B -100",
            "10 B 1",
            "1EB100000000000",
            "5 B 5",
            "5 S 5",
            "5 B 5:5 S 5"
    })
    public void testIllegalPrices(String priceLine) {
        assertEquals(PriceUtil.NO_PRICE, PriceUtil.getExactBuyPrice(priceLine));
        assertTrue(createEventFromString(priceLine).isCancelled());
    }

    @Test
    public void testRemovingTrailingZeroes() {
        assertEquals("S.75", ChestShopSign.getPrice(createEventFromString("S.7500000000").getSignLines()));
        assertEquals("S7500000000", ChestShopSign.getPrice(createEventFromString("S7500000000").getSignLines()));
        assertEquals("S.75:B.75", ChestShopSign.getPrice(createEventFromString("S.75000:B.75000").getSignLines()));
        assertEquals("S75000:B.75", ChestShopSign.getPrice(createEventFromString("S75000:B.75000").getSignLines()));
    }

    @Test
    public void testAddLeadingZeroToDecimal() {
        assertEquals("S0.75", ChestShopSign.getPrice(createEventFromString("S.75").getSignLines()));
        assertEquals("S 0.75", ChestShopSign.getPrice(createEventFromString("S .75").getSignLines()));
        assertEquals("S0.75:B0.75", ChestShopSign.getPrice(createEventFromString("S.75:B.75").getSignLines()));
        assertEquals("S 0.75 : B 0.75", ChestShopSign.getPrice(createEventFromString("S .75 : B .75").getSignLines()));
        assertEquals("S75000:B0.75", ChestShopSign.getPrice(createEventFromString("S75000:B0.75").getSignLines()));
        assertEquals("S75000 : B0.75", ChestShopSign.getPrice(createEventFromString("S75000 : B0.75").getSignLines()));
        assertEquals("S0.75 : 0.75B", ChestShopSign.getPrice(createEventFromString("S.75 : 0.75B").getSignLines()));
        assertEquals("0.75S : 0.75B", ChestShopSign.getPrice(createEventFromString(".75S : 0.75B").getSignLines()));
    }

    private static BigDecimal getExactSellPrice(PreShopCreationEvent event) {
        return PriceUtil.getExactSellPrice(ChestShopSign.getPrice(event.getSignLines()));
    }

    private static BigDecimal getExactBuyPrice(PreShopCreationEvent event) {
        return PriceUtil.getExactBuyPrice(ChestShopSign.getPrice(event.getSignLines()));
    }

    private static PreShopCreationEvent createEventFromString(String priceString) {
        PreShopCreationEvent event = new PreShopCreationEvent(null, null, getPriceString(priceString));
        onPreShopCreation(event);

        return event;
    }

}
