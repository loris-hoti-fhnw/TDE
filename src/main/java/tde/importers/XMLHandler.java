package tde.importers;

import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;
import tde.model.Coordinates;
import tde.model.Country;
import tde.model.LandArea;

import java.util.ArrayList;
import java.util.List;

public class XMLHandler extends DefaultHandler {

    private final List<Country> countries = new ArrayList<>();
    private final List<Country> cantons = new ArrayList<>();
    private final List<Country> districts = new ArrayList<>();
    private final List<Country> municipalities = new ArrayList<>();

    private final StringBuilder text = new StringBuilder();

    private String currentType;
    private String name;
    private int population;
    private double area;

    private List<LandArea.Area> areas;
    private List<LandArea.Area.Boundaries> boundaries;
    private List<Coordinates> coordinates;

    private double east;
    private double north;
    private double altitude;

    private boolean insideRelevantTerritory;
    private boolean insideSurface;
    private boolean insideBoundary;

    private int skippedCoordinates;
    private int skippedBoundaries;
    private int skippedSurfaces;
    private int skippedTerritories;

    @Override
    public void startDocument() {
        countries.clear();
        cantons.clear();
        districts.clear();
        municipalities.clear();

        resetCurrentTerritory();

        skippedCoordinates = 0;
        skippedBoundaries = 0;
        skippedSurfaces = 0;
        skippedTerritories = 0;
    }

    @Override
    public void startElement(String uri, String localName, String qName, Attributes attributes) {
        String tag = normalizeTag(localName, qName);
        text.setLength(0);

        switch (tag) {
            case "TLM_LANDESGEBIET",
                 "TLM_KANTONSGEBIET",
                 "TLM_BEZIRKSGEBIET",
                 "TLM_HOHEITSGEBIET" -> startTerritory(tag);

            case "SURFACE", "Surface" -> {
                if (insideRelevantTerritory) {
                    insideSurface = true;
                    boundaries = new ArrayList<>();
                }
            }

            case "BOUNDARY" -> {
                if (insideRelevantTerritory && insideSurface) {
                    insideBoundary = true;
                    coordinates = new ArrayList<>();
                }
            }
        }
    }

    @Override
    public void characters(char[] ch, int start, int length) {
        text.append(ch, start, length);
    }

    @Override
    public void endElement(String uri, String localName, String qName) {
        String tag = normalizeTag(localName, qName);
        String value = text.toString().trim();

        switch (tag) {
            case "Name", "NAME" -> {
                if (insideRelevantTerritory && !value.isBlank()) {
                    name = value;
                }
            }

            case "Einwohnerzahl" -> {
                if (insideRelevantTerritory) {
                    population = parseIntOrDefault(value, 0);
                }
            }

            case "Landesflaeche",
                 "Kantonsflaeche",
                 "Bezirksflaeche",
                 "Gem_Flaeche",
                 "Flaeche" -> {
                if (insideRelevantTerritory) {
                    area = parseDoubleOrDefault(value, 0.0);
                }
            }

            case "C1" -> {
                if (insideRelevantTerritory && insideBoundary) {
                    east = parseDoubleOrDefault(value, Double.NaN);
                }
            }

            case "C2" -> {
                if (insideRelevantTerritory && insideBoundary) {
                    north = parseDoubleOrDefault(value, Double.NaN);
                }
            }

            case "C3" -> {
                if (insideRelevantTerritory && insideBoundary) {
                    altitude = parseDoubleOrDefault(value, 0.0);
                }
            }

            case "COORD" -> endCoordinate();

            case "BOUNDARY" -> endBoundary();

            case "SURFACE", "Surface" -> endSurface();

            case "TLM_LANDESGEBIET",
                 "TLM_KANTONSGEBIET",
                 "TLM_BEZIRKSGEBIET",
                 "TLM_HOHEITSGEBIET" -> endTerritory(tag);
        }
    }

    private void startTerritory(String tag) {
        insideRelevantTerritory = true;
        currentType = tag;

        name = null;
        population = 0;
        area = 0.0;

        areas = new ArrayList<>();
        boundaries = null;
        coordinates = null;

        insideSurface = false;
        insideBoundary = false;
    }

    private void endCoordinate() {
        if (!insideRelevantTerritory || !insideBoundary || coordinates == null) {
            return;
        }

        if (Double.isNaN(east) || Double.isNaN(north)) {
            skippedCoordinates++;
            return;
        }

        coordinates.add(new Coordinates(east, north, altitude));

        east = Double.NaN;
        north = Double.NaN;
        altitude = 0.0;
    }

    private void endBoundary() {
        if (!insideRelevantTerritory || !insideSurface || !insideBoundary) {
            return;
        }

        if (boundaries == null || coordinates == null || coordinates.isEmpty()) {
            skippedBoundaries++;
        } else {
            try {
                boundaries.add(new LandArea.Area.Boundaries(coordinates));
            } catch (IllegalArgumentException e) {
                skippedBoundaries++;
            }
        }

        coordinates = null;
        insideBoundary = false;
    }

    private void endSurface() {
        if (!insideRelevantTerritory || !insideSurface) {
            return;
        }

        if (areas == null || boundaries == null || boundaries.isEmpty()) {
            skippedSurfaces++;
        } else {
            try {
                areas.add(new LandArea.Area(boundaries));
            } catch (IllegalArgumentException e) {
                skippedSurfaces++;
            }
        }

        boundaries = null;
        insideSurface = false;
    }

    private void endTerritory(String tag) {
        if (!insideRelevantTerritory) {
            return;
        }

        try {
            if (name == null || name.isBlank() || areas == null || areas.isEmpty()) {
                skippedTerritories++;
                return;
            }

            Country territory = new Country(
                    name,
                    population,
                    area,
                    new LandArea(areas)
            );

            switch (tag) {
                case "TLM_LANDESGEBIET" -> countries.add(territory);
                case "TLM_KANTONSGEBIET" -> cantons.add(territory);
                case "TLM_BEZIRKSGEBIET" -> districts.add(territory);
                case "TLM_HOHEITSGEBIET" -> municipalities.add(territory);
            }

        } catch (IllegalArgumentException e) {
            skippedTerritories++;
        } finally {
            resetCurrentTerritory();
        }
    }

    private void resetCurrentTerritory() {
        currentType = null;
        name = null;
        population = 0;
        area = 0.0;

        areas = null;
        boundaries = null;
        coordinates = null;

        east = Double.NaN;
        north = Double.NaN;
        altitude = 0.0;

        insideRelevantTerritory = false;
        insideSurface = false;
        insideBoundary = false;
    }

    private String normalizeTag(String localName, String qName) {
        String tag = localName != null && !localName.isBlank() ? localName : qName;

        if (tag.contains(":")) {
            tag = tag.substring(tag.lastIndexOf(":") + 1);
        }

        if (tag.contains(".")) {
            tag = tag.substring(tag.lastIndexOf(".") + 1);
        }

        return tag;
    }

    private int parseIntOrDefault(String value, int defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private double parseDoubleOrDefault(String value, double defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        try {
            return Double.parseDouble(value.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public List<Country> getCountries() {
        return countries;
    }

    public List<Country> getCantons() {
        return cantons;
    }

    public List<Country> getDistricts() {
        return districts;
    }

    public List<Country> getMunicipalities() {
        return municipalities;
    }

    public int getSkippedCoordinates() {
        return skippedCoordinates;
    }

    public int getSkippedBoundaries() {
        return skippedBoundaries;
    }

    public int getSkippedSurfaces() {
        return skippedSurfaces;
    }

    public int getSkippedTerritories() {
        return skippedTerritories;
    }

    public void printSummary() {
        System.out.println("XML loading finished.");
        System.out.println("Loaded countries: " + countries.size());
        System.out.println("Loaded cantons: " + cantons.size());
        System.out.println("Loaded districts: " + districts.size());
        System.out.println("Loaded municipalities: " + municipalities.size());
        System.out.println("Skipped coordinates: " + skippedCoordinates);
        System.out.println("Skipped boundaries: " + skippedBoundaries);
        System.out.println("Skipped surfaces: " + skippedSurfaces);
        System.out.println("Skipped territories: " + skippedTerritories);
    }
}