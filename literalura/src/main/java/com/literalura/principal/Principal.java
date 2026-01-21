package com.literalura.principal;

import com.literalura.model.*;
import com.literalura.repository.AutorRepository;
import com.literalura.repository.LibroRepository;
import com.literalura.service.ConsumoAPI;
import com.literalura.service.ConvierteDatos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.*;

public class Principal {

    private Scanner teclado = new Scanner(System.in);
    private ConsumoAPI consumoAPI = new ConsumoAPI();
    private ConvierteDatos conversor = new ConvierteDatos();
    private final String URL_BASE = "https://gutendex.com/books/";

    private LibroRepository libroRepository;
    private AutorRepository autorRepository;

    public Principal(LibroRepository libroRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
    }

    public void muestraMenu() {
        int opcion = -1;
        while (opcion != 0) {
            String menu = """
                    
                    Elija la opción a través de su número:
                    1- buscar libro por título
                    2- listar libros registrados
                    3- listar autores registrados
                    4- listar autores vivos en un determinado año
                    5- listar libros por idioma
                    0- salir
                    """;
            System.out.println(menu);

            try {
                opcion = teclado.nextInt();
                teclado.nextLine();

                switch (opcion) {
                    case 1 -> buscarLibroPorTitulo();
                    case 2 -> listarLibrosRegistrados();
                    case 3 -> listarAutoresRegistrados();
                    case 4 -> listarAutoresVivosPorAnio();
                    case 5 -> listarLibrosPorIdioma();
                    case 0 -> {
                        System.out.println("Cerrando aplicación...");
                        System.exit(0);
                    }
                    default -> System.out.println("Opción inválida");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
                teclado.nextLine();
                opcion = -1;
            }
        }
    }

    private void buscarLibroPorTitulo() {
        System.out.println("Ingrese el nombre del libro que desea buscar:");
        String titulo = teclado.nextLine();

        String json = consumoAPI.obtenerDatos(URL_BASE + "?search=" + titulo.replace(" ", "%20"));
        var datos = conversor.obtenerDatos(json, RespuestaAPI2.class);

        if (datos.results().isEmpty()) {
            System.out.println("\n Libro no encontrado en la API");
            return;
        }

        DatosLibro datosLibro = datos.results().get(0);

        Libro libroExistente = libroRepository.findByTituloContainsIgnoreCase(datosLibro.titulo());
        if (libroExistente != null) {
            System.out.println("\n El libro ya está registrado en la base de datos:");
            System.out.println(libroExistente);
            return;
        }

        Libro libro = new Libro(datosLibro);

        if (!datosLibro.autor().isEmpty()) {
            DatosAutor datosAutor = datosLibro.autor().get(0);
            Optional<Autor> autorBD = autorRepository.findByNombreContainsIgnoreCase(datosAutor.nombre());

            Autor autor;
            if (autorBD.isPresent()) {
                autor = autorBD.get();
            } else {
                autor = new Autor(datosAutor);
                autorRepository.save(autor);
            }
            libro.setAutor(autor);
        }

        libroRepository.save(libro);
        System.out.println("\n Libro guardado exitosamente:");
        System.out.println(libro);
    }



    private void listarLibrosRegistrados() {
        List<Libro> libros = libroRepository.findAll();
        libros.forEach(System.out::println);
    }

    private void listarAutoresRegistrados() {
        List<Autor> autores = autorRepository.findAll();
        autores.forEach(System.out::println);
    }

    private void listarAutoresVivosPorAnio() {
        System.out.println("Ingrese el año:");
        try {
            int anio = teclado.nextInt();
            teclado.nextLine();

            List<Autor> autores = autorRepository.findAutoresVivosEnAnio(anio);

            if (autores.isEmpty()) {
                System.out.println("\n No se encontraron autores vivos en el año " + anio);
                return;
            }

            System.out.println("\nAutores vivos en " + anio + ":\n");

            autores.forEach(autor -> {
                System.out.println(autor);
                System.out.println("---------------------------\n");
            });

        } catch (Exception e) {
            System.out.println("\n Por favor ingrese un año válido");
            teclado.nextLine();
        }
    }

    private void listarLibrosPorIdioma() {
        String menuIdiomas = """
            
            Seleccione el idioma:
            es - Español
            en - Inglés
            fr - Francés
            pt - Portugués
            
            Ingrese el código del idioma: 
            """;
        System.out.print(menuIdiomas);

        String idioma = teclado.nextLine().toLowerCase().trim();

        if (!idioma.equals("es") && !idioma.equals("en") &&
                !idioma.equals("fr") && !idioma.equals("pt")) {
            System.out.println("\n Idioma inválido. Solo se permiten: es, en, fr, pt");
            return;
        }

        List<Libro> libros = libroRepository.findByIdioma(idioma);

        if (libros.isEmpty()) {
            System.out.println("\n No hay libros registrados en ese idioma.");
            return;
        }

        System.out.println("\nLibros en " + idioma.toUpperCase() + ":\n");

        libros.forEach(System.out::println);
    }

}


@JsonIgnoreProperties(ignoreUnknown = true)
record RespuestaAPI2(List<DatosLibro> results) {}