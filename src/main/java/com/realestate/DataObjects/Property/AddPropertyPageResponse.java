package com.realestate.DataObjects.Property;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class AddPropertyPageResponse {

    private List<DropdownItem> propertyTypes;
    private List<CurrencyItem> currencies;
    private List<CityItem> cities;
    private List<ZoneItem> zones;
    private List<AgentItem> agents;
    private List<String> listingTypes;

    @Getter
    @AllArgsConstructor
    public static class DropdownItem {
        private Long id;
        private String name;
    }

    @Getter
    @AllArgsConstructor
    public static class CurrencyItem {
        private Long id;
        private String code;
        private String name;
    }

    @Getter
    @AllArgsConstructor
    public static class CityItem {
        private Long id;
        private String name;
    }

    @Getter
    @AllArgsConstructor
    public static class ZoneItem {
        private Long id;
        private String name;
        private Long cityId;
        private String cityName;
    }

    @Getter
    @AllArgsConstructor
    public static class AgentItem {
        private Long id;
        private String firstName;
        private String lastName;
    }
}
