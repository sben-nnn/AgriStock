package com.agristock.modules.Module12;

import com.agristock.model.AgriException;
import com.agristock.model.Models.Feature;
import com.agristock.model.Models.YieldRecord;
import com.agristock.service.AgriStockSystem;

public class ForecastService {
    private final AgriStockSystem sys;
    public ForecastService(AgriStockSystem sys) { this.sys = sys; }

    // Data structure: yields is a DynamicArray, so the new record is appended at the end (add).
    // The year and season are validated here, then joined into one label such as "2026 Dry".
    public void addYieldRecord(String crop, String yearText, String season, double yield, double demand) {
        if (!sys.checkPermission(Feature.FORECAST)) throw new AgriException("Access denied for your role.");
        if (crop == null || crop.trim().isEmpty()) throw new AgriException("Crop is required.");
        if (season == null || season.trim().isEmpty()) throw new AgriException("Choose a season.");

        String t = yearText == null ? "" : yearText.trim();
        int y;
        try { y = Integer.parseInt(t); }
        catch (NumberFormatException e) { throw new AgriException("Enter a valid 4-digit year."); }
        int now = sys.today().getYear();
        if (t.length() != 4 || y < 1900) throw new AgriException("Enter a valid 4-digit year.");
        if (y > now) throw new AgriException("Year cannot be later than the current year (" + now + ").");

        if (yield <= 0 || demand < 0) throw new AgriException("Yield must be positive and demand cannot be negative.");
        sys.yields.add(new YieldRecord(crop.trim(), y + " " + season.trim(), yield, demand));
    }

    public double[] yieldsFor(String crop, boolean demand) {
        int n = 0;
        for (YieldRecord y : sys.yields) if (y.crop.equalsIgnoreCase(crop)) n++;
        double[] out = new double[n];
        int i = 0;
        for (YieldRecord y : sys.yields) if (y.crop.equalsIgnoreCase(crop)) out[i++] = demand ? y.demand : y.yield;
        return out;
    }

    public static double movingAverage(double[] data, int window) {
        if (window <= 0 || data.length < window)
            throw new AgriException("Insufficient historical data points for a window of " + window + " seasons.");
        double sum = 0;
        for (int i = data.length - window; i < data.length; i++) sum += data[i];
        return sum / window;
    }

    public static double forecastSeedNeed(double[] yields, int window, double seedRatio) {
        return movingAverage(yields, window) * seedRatio;
    }

    public static double forecastSeedBudget(double[] yields, int window, double seedRatio, double costPerKg) {
        return forecastSeedNeed(yields, window, seedRatio) * costPerKg;
    }
}