package be.maaltijdboxen.deliveryservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

@Embeddable
public class DeliveryAddress {

    @Column(name = "recipient_name", nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String street;

    @Column(name = "house_number", nullable = false)
    private String houseNumber;

    @Column(name = "postal_code", nullable = false)
    private String postalCode;

    @Column(nullable = false)
    private String city;

    protected DeliveryAddress() {
    }

    public DeliveryAddress(String recipientName, String street, String houseNumber, String postalCode, String city) {
        this.recipientName = recipientName;
        this.street = street;
        this.houseNumber = houseNumber;
        this.postalCode = postalCode;
        this.city = city;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getStreet() {
        return street;
    }

    public String getHouseNumber() {
        return houseNumber;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getCity() {
        return city;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DeliveryAddress that)) {
            return false;
        }
        return Objects.equals(recipientName, that.recipientName)
                && Objects.equals(street, that.street)
                && Objects.equals(houseNumber, that.houseNumber)
                && Objects.equals(postalCode, that.postalCode)
                && Objects.equals(city, that.city);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipientName, street, houseNumber, postalCode, city);
    }
}
