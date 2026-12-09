
package com.ecom.inventory;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;
import java.util.Map;

@Path("/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class InventoryResource {

    @ConfigProperty(name = "quarkus.application.version")
    String version;

    private final List<Product> products = List.of(
        new Product(1, "Laptop", 25),
        new Product(2, "Monitor", 40),
        new Product(3, "Teclado", 60),
        new Product(4, "Mouse", 80),
        new Product(5, "Impresora", 0)
    );

    // Consulto todos los productos del inventario
    @GET
    public Map<String, Object> getInventory() {
        return Map.of(
            "service", "inventory-service",
            "version", version,
            "status", "UP",
            "products", products
        );
    }

    // Consulto un producto mediante su identificador
    @GET
    @Path("/{id}")
    public Response getProduct(@PathParam("id") int id) {

        return products.stream()
            .filter(product -> product.id() == id)
            .findFirst()
            .map(product -> Response.ok(
                Map.of(
                    "service", "inventory-service",
                    "version", version,
                    "id", product.id(),
                    "name", product.name(),
                    "stock", product.stock(),
                    "available", product.stock() > 0
                )
            ).build())
            .orElseGet(() -> Response
                .status(Response.Status.NOT_FOUND)
                .entity(Map.of(
                    "error", "Producto no encontrado",
                    "id", id
                ))
                .build());
    }

    // Consulto la version actual del microservicio
    @GET
    @Path("/version")
    public Map<String, String> getVersion() {
        return Map.of(
            "service", "inventory-service",
            "version", version
        );
    }

    public record Product(int id, String name, int stock) {
    }
}
