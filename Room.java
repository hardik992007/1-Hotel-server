// Room.java - Represents one hotel room
public class Room {
    int roomNumber;
    String roomType;      // Single, Double, Suite
    int pricePerNight;
    boolean isBooked;

    public Room(int roomNumber, String roomType, int pricePerNight) {
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.pricePerNight = pricePerNight;
        this.isBooked = false;
    }

    // Convert room data to JSON string
    public String toJson() {
        return "{\"roomNumber\":" + roomNumber +
               ",\"roomType\":\"" + roomType + "\"" +
               ",\"pricePerNight\":" + pricePerNight +
               ",\"isBooked\":" + isBooked + "}";
    }
}
