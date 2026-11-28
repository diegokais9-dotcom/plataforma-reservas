package com.reservas.plataformareservas.service;

import com.reservas.plataformareservas.dto.ReservaDto;
import com.reservas.plataformareservas.dto.ReservaRequestDto;
import com.reservas.plataformareservas.entity.Habitacion;
import com.reservas.plataformareservas.entity.Reserva;
import com.reservas.plataformareservas.entity.Usuario;
import com.reservas.plataformareservas.repository.HabitacionRepository;
import com.reservas.plataformareservas.repository.ReservaRepository;
import com.reservas.plataformareservas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final String EMAIL = "cliente@hotel.com";
    private static final LocalDate ENTRADA = LocalDate.of(2026, 12, 10);
    private static final LocalDate SALIDA = LocalDate.of(2026, 12, 13);

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private HabitacionRepository habitacionRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ReservaService reservaService;

    private Usuario usuario;
    private Habitacion habitacion;

    @BeforeEach
    void preparar() {
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail(EMAIL);

        habitacion = new Habitacion();
        habitacion.setId(10L);
        habitacion.setEstado("DISPONIBLE");
        habitacion.setPrecioNoche(new BigDecimal("120"));
    }

    private ReservaRequestDto request(LocalDate entrada, LocalDate salida) {
        ReservaRequestDto dto = new ReservaRequestDto();
        dto.setHabitacionId(10L);
        dto.setFechaEntrada(entrada);
        dto.setFechaSalida(salida);
        return dto;
    }

    private Reserva reservaDe(Usuario dueno, String estado) {
        Reserva r = new Reserva();
        r.setId(100L);
        r.setUsuario(dueno);
        r.setHabitacion(habitacion);
        r.setFechaEntrada(ENTRADA);
        r.setFechaSalida(SALIDA);
        r.setEstado(estado);
        r.setTotal(new BigDecimal("360"));
        return r;
    }

    private ResponseStatusException assertEstado(HttpStatus esperado, org.junit.jupiter.api.function.Executable accion) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, accion);
        assertEquals(esperado, ex.getStatusCode());
        return ex;
    }

    // ---------- crear ----------

    @Test
    @DisplayName("Crear: con fechas válidas guarda la reserva CONFIRMADA y calcula 3 noches x 120 = 360")
    void crear_ok_calculaTotalYConfirma() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(habitacionRepository.findById(10L)).thenReturn(Optional.of(habitacion));
        when(reservaRepository.contarCruces(10L, ENTRADA, SALIDA)).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservaDto resultado = reservaService.crear(request(ENTRADA, SALIDA), EMAIL);

        assertNotNull(resultado);
        ArgumentCaptor<Reserva> captor = ArgumentCaptor.forClass(Reserva.class);
        verify(reservaRepository).save(captor.capture());
        Reserva guardada = captor.getValue();

        assertEquals("CONFIRMADA", guardada.getEstado());
        assertEquals(0, new BigDecimal("360").compareTo(guardada.getTotal()));
        assertEquals(ENTRADA, guardada.getFechaEntrada());
        assertEquals(SALIDA, guardada.getFechaSalida());
        assertSame(usuario, guardada.getUsuario());
        assertSame(habitacion, guardada.getHabitacion());
    }

    @Test
    @DisplayName("Crear: si la salida es igual a la entrada responde 400")
    void crear_salidaIgualEntrada_lanza400() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));

        assertEstado(HttpStatus.BAD_REQUEST, () -> reservaService.crear(request(ENTRADA, ENTRADA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear: si la salida es anterior a la entrada responde 400")
    void crear_salidaAntesDeEntrada_lanza400() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));

        assertEstado(HttpStatus.BAD_REQUEST, () -> reservaService.crear(request(SALIDA, ENTRADA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear: si el usuario no existe responde 401")
    void crear_usuarioNoExiste_lanza401() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertEstado(HttpStatus.UNAUTHORIZED, () -> reservaService.crear(request(ENTRADA, SALIDA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear: si la habitación no existe responde 404")
    void crear_habitacionNoExiste_lanza404() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(habitacionRepository.findById(10L)).thenReturn(Optional.empty());

        assertEstado(HttpStatus.NOT_FOUND, () -> reservaService.crear(request(ENTRADA, SALIDA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear: si la habitación está en MANTENIMIENTO responde 409")
    void crear_habitacionEnMantenimiento_lanza409() {
        habitacion.setEstado("MANTENIMIENTO");
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(habitacionRepository.findById(10L)).thenReturn(Optional.of(habitacion));

        assertEstado(HttpStatus.CONFLICT, () -> reservaService.crear(request(ENTRADA, SALIDA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear: si las fechas se cruzan con otra reserva confirmada responde 409")
    void crear_fechasSeCruzan_lanza409() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(habitacionRepository.findById(10L)).thenReturn(Optional.of(habitacion));
        when(reservaRepository.contarCruces(10L, ENTRADA, SALIDA)).thenReturn(1L);

        assertEstado(HttpStatus.CONFLICT, () -> reservaService.crear(request(ENTRADA, SALIDA), EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    // ---------- cancelar ----------

    @Test
    @DisplayName("Cancelar: el dueño cancela su reserva y queda en CANCELADA")
    void cancelar_ok_cambiaEstado() {
        Reserva reserva = reservaDe(usuario, "CONFIRMADA");
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        reservaService.cancelar(100L, EMAIL);

        assertEquals("CANCELADA", reserva.getEstado());
        verify(reservaRepository).save(reserva);
    }

    @Test
    @DisplayName("Cancelar: si ya estaba cancelada responde 409")
    void cancelar_yaCancelada_lanza409() {
        Reserva reserva = reservaDe(usuario, "CANCELADA");
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

        assertEstado(HttpStatus.CONFLICT, () -> reservaService.cancelar(100L, EMAIL));

        verify(reservaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cancelar: si la reserva es de otro usuario responde 403")
    void cancelar_reservaDeOtroUsuario_lanza403() {
        Usuario otro = new Usuario();
        otro.setId(2L);
        Reserva reserva = reservaDe(otro, "CONFIRMADA");
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(reservaRepository.findById(100L)).thenReturn(Optional.of(reserva));

        assertEstado(HttpStatus.FORBIDDEN, () -> reservaService.cancelar(100L, EMAIL));

        assertEquals("CONFIRMADA", reserva.getEstado());
        verify(reservaRepository, never()).save(any());
    }

    // ---------- mis reservas ----------

    @Test
    @DisplayName("Mis reservas: devuelve las reservas del usuario autenticado")
    void misReservas_devuelveLasDelUsuario() {
        Reserva reserva = reservaDe(usuario, "CONFIRMADA");
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(reservaRepository.findByUsuarioIdOrderByFechaEntradaDesc(1L)).thenReturn(List.of(reserva));

        List<ReservaDto> resultado = reservaService.misReservas(EMAIL);

        assertEquals(1, resultado.size());
    }
}
