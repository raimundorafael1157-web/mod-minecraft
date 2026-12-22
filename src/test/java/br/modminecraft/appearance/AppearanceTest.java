package br.modminecraft.appearance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppearanceTest {
    @Test
    void humanAlwaysKeepsTheAccountSkin() {
        for (SkinSource skin : SkinSource.values()) {
            for (HairFit fit : HairFit.values()) {
                assertEquals(Appearance.HUMAN.withSkin(skin), new Appearance(Race.HUMAN, skin, fit, true));
            }
        }
    }

    @Test
    void outfitsFitEveryRaceButTheSaiyanLookDoesNot() {
        assertEquals(SkinSource.ACCOUNT, Appearance.HUMAN.withSkin(SkinSource.MOD).skin());
        for (SkinSource outfit : new SkinSource[]{SkinSource.JADE, SkinSource.BRASA, SkinSource.NEVOA}) {
            assertEquals(outfit, Appearance.HUMAN.withSkin(outfit).skin());
            assertFalse(Appearance.HUMAN.withSkin(outfit).tail());
            assertEquals(outfit, Appearance.HUMAN.withSkin(outfit).withRace(Race.SAIYAN).skin());
        }
    }

    @Test
    void modSkinAlwaysHasTheTail() {
        assertTrue(new Appearance(Race.SAIYAN, SkinSource.MOD, HairFit.STANDARD, false).tail());
        assertTrue(new Appearance(Race.SAIYAN, SkinSource.MOD, HairFit.STANDARD, true).withTail(false).tail());
    }

    @Test
    void tailStartsOffOnTheAccountSkin() {
        Appearance saiyan = Appearance.HUMAN.withRace(Race.SAIYAN);
        assertFalse(saiyan.tail());
        assertTrue(saiyan.hasHair());
        assertFalse(saiyan.withSkin(SkinSource.MOD).withSkin(SkinSource.ACCOUNT).tail());
        assertTrue(saiyan.withTail(true).tail());
    }
}
