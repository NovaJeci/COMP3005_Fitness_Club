package app;
import services.*;
import util.BusinessRuleException;
import java.time.*;
public class PTMenu {
 private final Input in; private final PTService service=new PTService();
 public PTMenu(Input in){this.in=in;}
 private long id(String label){return Long.parseLong(in.text(label));}
 private LocalDateTime start(){return LocalDateTime.of(in.date("Date (yyyy-mm-dd): "),LocalTime.parse(in.text("Start (HH:mm): ")));}
 public void run(Long member){while(true){System.out.println("\n1. List my PT sessions\n2. Book PT\n3. Reschedule PT\n4. Cancel PT\n0. Back");int c=in.choice("Choose: ",0,4);if(c==0)return;try{switch(c){case 1->service.list(member).forEach(System.out::println);case 2->{new TrainerService().trainers().forEach(System.out::println);long trainer=id("Trainer ID: ");new RoomBookingService().getRooms().forEach(System.out::println);System.out.println("Booked PT #"+service.book(member,trainer,id("Room ID: "),start()));}case 3->{service.list(member).forEach(System.out::println);long session=id("Session ID: ");new RoomBookingService().getRooms().forEach(System.out::println);service.reschedule(member,session,id("Room ID: "),start());System.out.println("Rescheduled.");}case 4->{service.list(member).forEach(System.out::println);service.cancel(member,id("Session ID: "));System.out.println("Cancelled.");}}}catch(BusinessRuleException|DateTimeException|NumberFormatException e){System.out.println("! "+e.getMessage());}}}
}
