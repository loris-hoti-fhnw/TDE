package tde.importers;

import tde.model.Address;
import tde.model.Coordinates;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class CSVLoader {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public List<Address> readAddressData(File file) throws IOException {

        List<Address> addresses = new ArrayList<>();
        int skippedLines = 0;

        try (BufferedReader reader = Files.newBufferedReader(file.toPath())) {

            // Header überspringen
            reader.readLine();

            String line;

            while ((line = reader.readLine()) != null) {

                try {
                    String[] parts = line.split(";", -1);

                    // Sicherheitscheck
                    if (parts.length < 17) {
                        skippedLines++;
                        continue;
                    }

                    String streetName = emptyToNull(parts[4]);
                    String number = emptyToNull(parts[5]);
                    String category = emptyToNull(parts[6]);
                    String buildingName = emptyToNull(parts[7]);
                    String zipLabel = emptyToNull(parts[8]);
                    String communityName = emptyToNull(parts[10]);
                    String canton = emptyToNull(parts[11]);
                    String status = emptyToNull(parts[12]);

                    boolean official = Boolean.parseBoolean(parts[13]);

                    LocalDate modified =
                            LocalDate.parse(parts[14], DATE_FORMAT);

                    double east = Double.parseDouble(parts[15]);
                    double north = Double.parseDouble(parts[16]);

                    Coordinates coordinates =
                            new Coordinates(east, north, 0);

                    Address address = new Address(
                            coordinates,
                            modified,
                            number,
                            official,
                            status,
                            category,
                            buildingName,
                            canton,
                            communityName,
                            streetName,
                            zipLabel
                    );

                    addresses.add(address);

                } catch (Exception e) {
                    skippedLines++;
                }
            }
        }

        System.out.println("CSV loading finished.");
        System.out.println("Loaded addresses: " + addresses.size());
        System.out.println("Skipped lines: " + skippedLines);

        return addresses;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}