package ru.itmo.serv1.resource;

import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import ru.itmo.serv1.model.*;
import ru.itmo.serv1.service.PersonValidation;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

final class PersonJson {
    private PersonJson() {
    }

    static Person input(String body) {
        JsonObject object = PersonValidation.input(body);
        JsonObject coordinates = object.getJsonObject("coordinates");
        JsonObject location = object.isNull("location") ? null : object.getJsonObject("location");
        return new Person(object.getString("name"),
                new Coordinates(coordinates.getJsonNumber("x").bigDecimalValue(),
                        coordinates.getJsonNumber("y").bigIntegerValueExact()),
                object.getJsonNumber("height").bigIntegerValueExact(),
                object.isNull("birthday") ? null : LocalDate.parse(object.getString("birthday")),
                object.isNull("weight") ? null : object.getJsonNumber("weight").bigIntegerValueExact(),
                Country.valueOf(object.getString("nationality")),
                Color.valueOf(object.getString("hairColor")),
                Color.valueOf(object.getString("eyeColor")),
                location == null ? null : new Location(location.getJsonNumber("x").bigIntegerValueExact(),
                        location.getJsonNumber("y").bigIntegerValueExact(), location.getString("name", null)));
    }

    static JsonObject output(Person person) {
        JsonObjectBuilder result = Json.createObjectBuilder()
                .add("id", person.getId())
                .add("name", person.getName())
                .add("coordinates", Json.createObjectBuilder()
                        .add("x", person.getCoordinates().getX())
                        .add("y", person.getCoordinates().getY()))
                .add("creationDate", person.getCreationDate().withOffsetSameInstant(ZoneOffset.UTC)
                        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
                .add("height", person.getHeight())
                .add("nationality", person.getNationality().name())
                .add("hairColor", person.getHairColor().name())
                .add("eyeColor", person.getEyeColor().name());
        if (person.getBirthday() == null) result.addNull("birthday");
        else result.add("birthday", person.getBirthday().toString());
        if (person.getWeight() == null) result.addNull("weight");
        else result.add("weight", person.getWeight());
        Location location = person.getLocation();
        if (location == null) result.addNull("location");
        else {
            JsonObjectBuilder value = Json.createObjectBuilder().add("x", location.getX()).add("y", location.getY());
            if (location.getName() == null) value.addNull("name");
            else value.add("name", location.getName());
            result.add("location", value);
        }
        return result.build();
    }

    static JsonObject output(PersonPage page) {
        JsonArrayBuilder array = Json.createArrayBuilder();
        page.items().forEach(person -> array.add(output(person)));
        JsonObjectBuilder result = Json.createObjectBuilder().add("items", array);
        if (page.nextOffset() == null) result.addNull("nextoffset");
        else result.add("nextoffset", page.nextOffset());
        return result.build();
    }
}
