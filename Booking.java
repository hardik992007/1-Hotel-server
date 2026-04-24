// Booking.java - Represents a guest booking
public class Booking {
    int bookingId;
    String guestName;
    String phone;
    String roomType;
    int roomNumber;
    int daysStayed;
    int totalBill;

    public Booking(int bookingId, String guestName, String phone,
                   String roomType, int roomNumber, int daysStayed, int pricePerNight) {
        this.bookingId   = bookingId;
        this.guestName   = guestName;
        this.phone       = phone;
        this.roomType    = roomType;
        this.roomNumber  = roomNumber;
        this.daysStayed  = daysStayed;
        this.totalBill   = pricePerNight * daysStayed;  // bill auto calculated
    }

    // Convert booking data to JSON string
    public String toJson() {
        return "{\"bookingId\":" + bookingId +
               ",\"guestName\":\"" + guestName + "\"" +
               ",\"phone\":\"" + phone + "\"" +
               ",\"roomType\":\"" + roomType + "\"" +
               ",\"roomNumber\":" + roomNumber +
               ",\"daysStayed\":" + daysStayed +
               ",\"totalBill\":" + totalBill + "}";
    }
}
