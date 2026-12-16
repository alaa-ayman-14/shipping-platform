package auth;

import java.io.Serial;
import java.util.UUID;
import java.io.Serializable;
public class Address implements Cloneable,Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String addressId;
    private String label;
    private String contactName;
    private String phone;
    private String street;
    private String city;
    private String country;

    public Address(String addressId, String label, String contactName, String phone, String street, String city, String country) {
        this.addressId = addressId;
        this.label = label;
        this.contactName = contactName;
        this.phone = phone;
        this.street = street;
        this.city = city;
        this.country = country;
    }
    public Address(Address source) {
        this.addressId = "ADDR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.label = source.label + " (Copy)";
        this.contactName = source.contactName;
        this.phone = source.phone;
        this.street = source.street;
        this.city = source.city;
        this.country = source.country;
    }
    @Override
    public Address clone() {return new Address(this);}

    public String getAddressId() { return addressId; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    @Override
    public String toString() {
        return label + " - " + street + ", " + city + ", " + country;
    }
}