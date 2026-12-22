package com.glaciteprofit.session;

import java.util.LinkedHashMap;
import java.util.Map;

public class SessionData {
    public String id;
    public String name;
    public String zone;
    public long startedAt;
    public long endedAt;
    public long elapsedSeconds;
    public String priceMode;
    public double totalCoins;
    public double minedCoins;
    public double mobCoins;
    public double automatonCoins;
    public double coinsPerHour;
    public Map<String, Integer> drops = new LinkedHashMap<>();
    public Map<String, Double> priceSnapshot = new LinkedHashMap<>();
}
