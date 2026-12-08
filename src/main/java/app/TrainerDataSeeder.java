package app;
import models.*;
import util.Tx;
public class TrainerDataSeeder {
 public static void seed(){Tx.run(s->{if(s.createQuery("select count(t) from Trainer t",Long.class).getSingleResult()==0){s.persist(new Trainer("Jamie","Lee","jamie@fitnessclub.example","Strength"));s.persist(new Trainer("Taylor","Patel","taylor@fitnessclub.example","Cardio"));}});}
}
