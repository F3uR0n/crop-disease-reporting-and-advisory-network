package com.cdran.service;

import com.cdran.model.entity.DiseaseCase;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Finds a typed place name ("Rampur village, Savar, Dhaka") on the map, and the other way round.
 * Farmers do not know their latitude and longitude, but outbreak detection and area alerts need them.
 * The districts and upazilas are in places.csv, so no outside map service is called.
 */
@Service
public class PlaceService {

    /** A district (name = district) or an upazila, with the position of its centre. */
    public record Place(String nameEn, String nameBn, String districtEn, String districtBn,
                        double latitude, double longitude) {

        public boolean isDistrict() {
            return nameEn.equals(districtEn);
        }

        public String label(String language) {
            boolean bangla = "bn".equals(language);
            String name = bangla ? nameBn : nameEn;
            return isDistrict() ? name : name + ", " + (bangla ? districtBn : districtEn);
        }
    }

    /** Older and alternative spellings that people still use, in normalized form. */
    private static final Map<String, String> SPELLINGS = Map.ofEntries(
            Map.entry("jessore", "jashore"), Map.entry("comilla", "cumilla"), Map.entry("bogra", "bogura"),
            Map.entry("chittagong", "chattogram"), Map.entry("barisal", "barishal"),
            Map.entry("jhalokathi", "jhalokati"), Map.entry("jhalakathi", "jhalokati"),
            Map.entry("netrakona", "netrokona"), Map.entry("maulvibazar", "moulvibazar"),
            Map.entry("laxmipur", "lakshmipur"), Map.entry("khagrachhari", "khagrachari"),
            Map.entry("নেত্রকোনা", "নেত্রকোণা"), Map.entry("মৌলভিবাজার", "মৌলভীবাজার"));

    private final List<Place> places = load();

    /** All places, for the suggestions under the location box. */
    public List<Place> all() {
        return places;
    }

    /**
     * The upazila or district named in the text. Several upazilas share a name (there are four Kaliganj), so
     * the district decides. Empty if no place is named or the text fits more than one.
     */
    public Optional<Place> find(String text) {
        String typed = normalize(text);
        List<Place> districts = places.stream().filter(Place::isDistrict).filter(p -> isNamedIn(typed, p)).toList();
        List<Place> upazilas = places.stream().filter(p -> !p.isDistrict()).filter(p -> isNamedIn(typed, p))
                .sorted(Comparator.comparingInt((Place p) -> p.nameEn().length()).reversed())
                .toList();

        Optional<Place> inNamedDistrict = upazilas.stream()
                .filter(u -> districts.stream().anyMatch(d -> d.districtEn().equals(u.districtEn())))
                .findFirst();
        if (inNamedDistrict.isPresent()) {
            return inNamedDistrict;
        }
        if (!districts.isEmpty()) {
            // An address ends with the district: in "Sherpur, Sylhet" the district is Sylhet.
            return districts.stream().max(Comparator.comparingInt(d -> positionIn(typed, d)));
        }
        return upazilas.size() == 1 ? Optional.of(upazilas.get(0)) : Optional.empty();
    }

    /** The upazila or district whose centre is closest to a GPS position. */
    public Place nearest(double latitude, double longitude) {
        return places.stream()
                .min(Comparator.comparingDouble(
                        p -> GeoDistance.km(latitude, longitude, p.latitude(), p.longitude())))
                .orElseThrow();
    }

    /** Text shown for the location of a case. Cases from before places could be typed only have a position. */
    public String describe(DiseaseCase diseaseCase, String language) {
        return diseaseCase.getLocationName() != null ? diseaseCase.getLocationName()
                : nearest(diseaseCase.getLatitude(), diseaseCase.getLongitude()).label(language);
    }

    // ---------------------------------------------------------------- helpers

    private static boolean isNamedIn(String typed, Place place) {
        return positionIn(typed, place) >= 0;
    }

    private static int positionIn(String typed, Place place) {
        return Math.max(typed.lastIndexOf(normalize(place.nameEn())), typed.lastIndexOf(normalize(place.nameBn())));
    }

    /** " savar dhaka ": lower case, single spaces, no punctuation. The outer spaces make matches whole words. */
    private static String normalize(String text) {
        if (text == null) {
            return " ";
        }
        String clean = Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
                .replaceAll("['’\u200c\u200d]", "")
                .replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").trim();
        StringBuilder result = new StringBuilder(" ");
        for (String word : clean.split(" ")) {
            result.append(SPELLINGS.getOrDefault(word, word)).append(' ');
        }
        return result.toString();
    }

    private static List<Place> load() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("places.csv").getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines().filter(line -> !line.startsWith("#")).map(line -> line.split(","))
                    .map(f -> new Place(f[0], f[1], f[2], f[3], Double.parseDouble(f[4]), Double.parseDouble(f[5])))
                    .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("places.csv could not be read", ex);
        }
    }
}
