package projetWdfly;


import javax.ws.rs.core.MediaType;

@javax.ws.rs.Path("/hello")
public class MyResource {

    @javax.ws.rs.GET
    @javax.ws.rs.Produces(MediaType.TEXT_PLAIN)
    public String sayHello() {
        return "Bonjour ! RESTEeasy fonctionne sur WildFly.";
    }
}