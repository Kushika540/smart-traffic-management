package com.smarttraffic.service;

import com.smarttraffic.db.DB;
import com.smarttraffic.edge.EdgeNode;

import java.io.*;

/**
 * Imports intersections from a CSV file (Strings, Arrays, Loops - Module I).
 * Expected columns:  name,latitude,longitude,num_roads
 */
public final class CsvImporter {
    private CsvImporter() {}

    /** @return {imported, skipped} */
    public static int[] importIntersections(File file) throws IOException {
        int imported = 0, skipped = 0;
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            String line;
            boolean header = true;
            while ((line = in.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] f = line.split(",");
                try {
                    String name = f[0].trim();
                    double lat = Double.parseDouble(f[1].trim());
                    double lon = Double.parseDouble(f[2].trim());
                    int roads = f.length > 3 ? Integer.parseInt(f[3].trim()) : 4;
                    long id = DB.update("INSERT INTO traffic_intersections (name, latitude, longitude, num_roads) VALUES (?,?,?,?)",
                            name, lat, lon, roads);
                    for (String road : EdgeNode.ROADS) {
                        DB.update("INSERT INTO traffic_signals (intersection_id, road_name) VALUES (?, ?)", id, road);
                    }
                    imported++;
                } catch (RuntimeException e) {   // bad number, missing column or duplicate name
                    skipped++;
                }
            }
        }
        Audit.log("CSV_IMPORT", imported + " intersections imported, " + skipped + " skipped from " + file.getName());
        return new int[]{imported, skipped};
    }
}
