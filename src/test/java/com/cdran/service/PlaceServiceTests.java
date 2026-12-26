package com.cdran.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PlaceServiceTests {

    private final PlaceService service = new PlaceService();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Rampur village, Savar, Dhaka | Savar, Dhaka",
            "savar | Savar, Dhaka",
            "Kaliganj, Gazipur | Kaliganj, Gazipur",
            "Sherpur, Bogra | Sherpur, Bogura",
            "Nakla, Sherpur | Nakla, Sherpur",
            "Jessore | Jashore",
            "cox's bazar | Cox's Bazar",
            "Unknown village, Rangpur | Rangpur",
            "রামপুর, সাভার, ঢাকা | Savar, Dhaka",
            "বগুড়া | Bogura",
            "কুষ্টিয়া | Kushtia"})
    void findsTypedPlaces(String typed, String expected) {
        assertThat(service.find(typed)).map(p -> p.label("en")).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Kaliganj", "my field", "London", "   "})
    void unknownOrAmbiguousPlacesAreNotGuessed(String typed) {
        assertThat(service.find(typed)).isEmpty();
    }

    @Test
    void everySuggestionIsUnderstoodInBothLanguages() {
        for (PlaceService.Place place : service.all()) {
            assertThat(service.find(place.label("en"))).as(place.label("en"))
                    .map(p -> p.districtEn()).contains(place.districtEn());
            assertThat(service.find(place.label("bn"))).as(place.label("bn"))
                    .map(p -> p.districtEn()).contains(place.districtEn());
        }
        assertThat(service.all().stream().filter(PlaceService.Place::isDistrict)).hasSize(64);
    }

    @Test
    void nearestPlaceIsNamedInThePageLanguage() {
        assertThat(service.nearest(23.17, 89.21).label("bn")).startsWith("যশোর");
    }
}
