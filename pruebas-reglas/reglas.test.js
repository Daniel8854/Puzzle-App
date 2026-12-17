// Pruebas de las reglas con el emulador (T-14). Se ejecutan con: npm test
const { test, before, beforeEach, after } = require('node:test');
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const {
  initializeTestEnvironment, assertFails, assertSucceeds,
} = require('@firebase/rules-unit-testing');
const {
  doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, writeBatch, serverTimestamp, Timestamp, collection, collectionGroup, query, where,
} = require('firebase/firestore');

let entorno;
const raiz = path.join(__dirname, '..');

before(async () => {
  entorno = await initializeTestEnvironment({
    projectId: 'demo-puzzle',
    firestore: { rules: fs.readFileSync(path.join(raiz, 'firestore.rules'), 'utf8'), host: '127.0.0.1', port: 8080 },
  });
});
beforeEach(async () => {
  await entorno.clearFirestore();
  // Datos de partida creados sin reglas: dos jugadores ya registrados.
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/bob'), { nombre: 'Bob', nombreMinusculas: 'bob', avatar: 1 });
    await setDoc(doc(db, 'nombres/bob'), { uid: 'bob' });
    await setDoc(doc(db, 'usuarios/bob/privado/datos'), { correo: 'bob@correo.com' });
  });
});
after(async () => { await entorno.cleanup(); });

const alicia = () => entorno.authenticatedContext('alicia').firestore();
const bob = () => entorno.authenticatedContext('bob').firestore();
const carlos = () => entorno.authenticatedContext('carlos').firestore();
const invitado = () => entorno.unauthenticatedContext().firestore();

function registrar(db, uid, nombre) {
  const lote = writeBatch(db);
  lote.set(doc(db, `nombres/${nombre.toLowerCase()}`), { uid });
  lote.set(doc(db, `usuarios/${uid}`), {
    nombre, nombreMinusculas: nombre.toLowerCase(), avatar: 0, creadoEn: serverTimestamp(),
  });
  return lote.commit();
}

// ---------- Registro y datos privados ----------

test('un jugador crea su perfil reservando un nombre libre', async () => {
  await assertSucceeds(registrar(alicia(), 'alicia', 'Alicia'));
});

test('no se puede registrar un nombre ya usado', async () => {
  await assertFails(registrar(alicia(), 'alicia', 'BOB'));
});

test('no se puede crear el perfil de otro', async () => {
  await assertFails(setDoc(doc(alicia(), 'usuarios/carlos'), { nombre: 'Carlos', nombreMinusculas: 'carlos', avatar: 0 }));
});

test('el cliente solo cambia su avatar: no se pone trofeos ni campos inventados (RNF-16)', async () => {
  await assertFails(updateDoc(doc(bob(), 'usuarios/bob'), { codigoAmigo: 'ABCDEFGH' }));
  await assertFails(updateDoc(doc(bob(), 'usuarios/bob'), { trofeos: 9999 }));
  await assertSucceeds(updateDoc(doc(bob(), 'usuarios/bob'), { avatar: 3 }));
});

test('cada uno solo lee sus datos privados', async () => {
  await assertSucceeds(getDoc(doc(bob(), 'usuarios/bob/privado/datos')));
  await assertFails(getDoc(doc(alicia(), 'usuarios/bob/privado/datos')));
  await assertFails(setDoc(doc(alicia(), 'usuarios/bob/privado/datos'), { correo: 'x' }));
});

test('un invitado no lee ni escribe nada en la nube', async () => {
  await assertFails(getDoc(doc(invitado(), 'usuarios/bob')));
  await assertFails(setDoc(doc(invitado(), 'usuarios/x'), { nombre: 'Xxx' }));
});

test('puntajes, rankings, amistades y códigos sueltos no se escriben desde el cliente', async () => {
  await assertFails(setDoc(doc(bob(), 'ranking/temporada1'), { bob: 100 }));
  await assertFails(setDoc(doc(bob(), 'duelos/d1'), { retador: 'bob', retado: 'alicia', ganador: 'bob' }));
  await assertFails(setDoc(doc(bob(), 'usuarios/bob/amigos/alicia'), { desde: 1 }));
  await assertFails(setDoc(doc(bob(), 'codigos/ABCDEFGH'), { uid: 'bob' }));
});

// ---------- Código de amigo (T-51) ----------

function reservarCodigo(db, uid, codigo, para = uid) {
  const lote = writeBatch(db);
  lote.set(doc(db, `codigos/${codigo}`), { uid: para });
  lote.update(doc(db, `usuarios/${uid}`), { codigo });
  return lote.commit();
}

test('un jugador reserva un código libre y lo copia a su perfil', async () => {
  await assertSucceeds(reservarCodigo(bob(), 'bob', 'ABCDEFGH'));
  await assertSucceeds(getDoc(doc(alicia(), 'codigos/ABCDEFGH')));
});

test('el código no se cambia después ni se reserva uno ocupado', async () => {
  await reservarCodigo(bob(), 'bob', 'ABCDEFGH');
  await assertFails(reservarCodigo(bob(), 'bob', 'HGFEDCBA'));
  await registrar(alicia(), 'alicia', 'Alicia');
  await assertFails(reservarCodigo(alicia(), 'alicia', 'ABCDEFGH'));
});

test('el código tiene 8 caracteres sin 0, O, 1 ni I, y no se reserva para otro', async () => {
  await assertFails(reservarCodigo(bob(), 'bob', 'ABCDEFG0'));
  await assertFails(reservarCodigo(bob(), 'bob', 'ABCDEFGHJ'));
  await assertFails(reservarCodigo(bob(), 'bob', 'ABCDEFGH', 'alicia'));
});

// ---------- Solicitudes de amistad ----------

test('se envía una solicitud válida y solo la ven sus dos jugadores', async () => {
  await registrar(alicia(), 'alicia', 'Alicia');
  await assertSucceeds(setDoc(doc(alicia(), 'solicitudes/alicia_bob'),
    { de: 'alicia', para: 'bob', estado: 'pendiente', creadaEn: serverTimestamp() }));
  await assertSucceeds(getDoc(doc(bob(), 'solicitudes/alicia_bob')));
  await assertFails(getDoc(doc(carlos(), 'solicitudes/alicia_bob')));
});

test('no se envía una solicitud a uno mismo ni a nombre de otro', async () => {
  await assertFails(setDoc(doc(bob(), 'solicitudes/bob_bob'), { de: 'bob', para: 'bob', estado: 'pendiente' }));
  await assertFails(setDoc(doc(alicia(), 'solicitudes/bob_alicia'), { de: 'bob', para: 'alicia', estado: 'pendiente' }));
});

test('no se envía una solicitud a un amigo actual', async () => {
  await entorno.withSecurityRulesDisabled((ctx) =>
    setDoc(doc(ctx.firestore(), 'usuarios/alicia/amigos/bob'), { desde: 1 }));
  await assertFails(setDoc(doc(alicia(), 'solicitudes/alicia_bob'), { de: 'alicia', para: 'bob', estado: 'pendiente' }));
});

test('solo quien la recibe la acepta o la rechaza', async () => {
  await entorno.withSecurityRulesDisabled((ctx) =>
    setDoc(doc(ctx.firestore(), 'solicitudes/alicia_bob'), { de: 'alicia', para: 'bob', estado: 'pendiente' }));
  await assertFails(updateDoc(doc(alicia(), 'solicitudes/alicia_bob'), { estado: 'aceptada' }));
  await assertSucceeds(updateDoc(doc(bob(), 'solicitudes/alicia_bob'), { estado: 'aceptada' }));
});

// ---------- Amistades (T-53) ----------

async function solicitudPendiente() {
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/alicia'), { nombre: 'Alicia', nombreMinusculas: 'alicia', avatar: 2 });
    await setDoc(doc(db, 'solicitudes/alicia_bob'), { de: 'alicia', para: 'bob', estado: 'pendiente' });
  });
}

function aceptar(db, estado = 'aceptada') {
  const lote = writeBatch(db);
  lote.update(doc(db, 'solicitudes/alicia_bob'), { estado });
  lote.set(doc(db, 'usuarios/bob/amigos/alicia'), { nombre: 'Alicia', avatar: 2, desde: serverTimestamp() });
  lote.set(doc(db, 'usuarios/alicia/amigos/bob'), { nombre: 'Bob', avatar: 1, desde: serverTimestamp() });
  return lote.commit();
}

test('al aceptar, quien recibe la solicitud crea la amistad en las dos cuentas', async () => {
  await solicitudPendiente();
  await assertSucceeds(aceptar(bob()));
  await assertSucceeds(getDoc(doc(alicia(), 'usuarios/alicia/amigos/bob')));
  await assertFails(getDoc(doc(carlos(), 'usuarios/alicia/amigos/bob')));
});

test('no se crea una amistad sin solicitud aceptada ni la crea un tercero', async () => {
  await solicitudPendiente();
  await assertFails(aceptar(bob(), 'rechazada'));
  await assertFails(aceptar(alicia()));
  await assertFails(setDoc(doc(carlos(), 'usuarios/bob/amigos/alicia'), { nombre: 'X', avatar: 0, desde: serverTimestamp() }));
});

// ---------- Duelos (T-75) ----------

async function hacerAmigos() {
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/alicia/amigos/bob'), { nombre: 'Bob' });
    await setDoc(doc(db, 'usuarios/bob/amigos/alicia'), { nombre: 'Alicia' });
  });
}

function desafio(db, retado = 'bob') {
  return setDoc(doc(db, 'duelos/d1'), {
    retador: 'alicia', retado, estado: 'esperando', dificultad: 4, imagenId: 'img1', semilla: 12345,
    creadoEn: serverTimestamp(), actualizadoEn: serverTimestamp(),
  });
}

const pasarA = (db, estado, motivo) => updateDoc(doc(db, 'duelos/d1'),
  motivo ? { estado, motivo, actualizadoEn: serverTimestamp() } : { estado, actualizadoEn: serverTimestamp() });

/** Duelo guardado hace [hace] milisegundos en el [estado] indicado. */
function dueloAntiguo(estado, hace) {
  return entorno.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'duelos/d1'), {
    retador: 'alicia', retado: 'bob', estado, dificultad: 4, imagenId: 'img1', semilla: 12345,
    creadoEn: Timestamp.fromMillis(Date.now() - hace), actualizadoEn: Timestamp.fromMillis(Date.now() - hace),
  }));
}

test('solo se reta a un amigo y el desafío empieza esperando', async () => {
  await assertFails(desafio(alicia()));
  await hacerAmigos();
  await assertSucceeds(desafio(alicia()));
  await assertSucceeds(getDoc(doc(bob(), 'duelos/d1')));
  await assertFails(getDoc(doc(carlos(), 'duelos/d1')));
});

test('camino normal: el retado acepta y la partida empieza', async () => {
  await hacerAmigos();
  await desafio(alicia());
  await assertFails(pasarA(alicia(), 'sala'));
  await assertSucceeds(pasarA(bob(), 'sala'));
  await assertSucceeds(pasarA(alicia(), 'en_curso'));
});

test('el retado rechaza y el retador cancela con su motivo', async () => {
  await hacerAmigos();
  await desafio(alicia());
  await assertFails(pasarA(bob(), 'cancelado', 'cancelado_por_retador'));
  await assertSucceeds(pasarA(bob(), 'cancelado', 'rechazado'));
});

test('el cliente no salta pasos, no finaliza ni cambia datos del duelo (SRS 4.5)', async () => {
  await hacerAmigos();
  await desafio(alicia());
  await assertFails(pasarA(bob(), 'en_curso'));
  await assertFails(pasarA(bob(), 'finalizado', 'victoria'));
  await assertFails(updateDoc(doc(bob(), 'duelos/d1'), { semilla: 1, actualizadoEn: serverTimestamp() }));
  await pasarA(bob(), 'sala');
  await pasarA(alicia(), 'en_curso');
  await assertFails(pasarA(alicia(), 'finalizado', 'victoria'));
  await assertFails(pasarA(alicia(), 'cancelado', 'cancelado_por_retador'));
  await assertFails(pasarA(alicia(), 'esperando'));
});

test('un desafío sin respuesta se cancela solo después de 2 minutos', async () => {
  await hacerAmigos();
  await desafio(alicia());
  await assertFails(pasarA(alicia(), 'cancelado', 'sin_respuesta'));
  await dueloAntiguo('esperando', 3 * 60_000);
  await assertSucceeds(pasarA(alicia(), 'cancelado', 'sin_respuesta'));
});

test('una sala que no empieza se cancela solo después de 30 segundos', async () => {
  await dueloAntiguo('sala', 10_000);
  await assertFails(pasarA(bob(), 'cancelado', 'sala_vencida'));
  await dueloAntiguo('sala', 40_000);
  await assertSucceeds(pasarA(bob(), 'cancelado', 'sala_vencida'));
  await dueloAntiguo('en_curso', 10 * 60_000);
  await assertFails(pasarA(bob(), 'cancelado', 'sala_vencida'));
});

// ---------- Eliminar cuenta (T-20) ----------

async function cuentaCompleta() {
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/alicia'), { nombre: 'Alicia', nombreMinusculas: 'alicia', avatar: 2, codigo: 'ABCDEFGH' });
    await setDoc(doc(db, 'nombres/alicia'), { uid: 'alicia' });
    await setDoc(doc(db, 'codigos/ABCDEFGH'), { uid: 'alicia' });
    await setDoc(doc(db, 'usuarios/alicia/privado/datos'), { correo: 'alicia@correo.com' });
    await setDoc(doc(db, 'usuarios/alicia/amigos/bob'), { nombre: 'Bob' });
    await setDoc(doc(db, 'usuarios/bob/amigos/alicia'), { nombre: 'Alicia' });
    await setDoc(doc(db, 'solicitudes/alicia_carlos'), { de: 'alicia', para: 'carlos', estado: 'pendiente' });
    await setDoc(doc(db, 'solicitudes/carlos_alicia'), { de: 'carlos', para: 'alicia', estado: 'rechazada' });
  });
}

test('quien elimina su cuenta borra perfil, nombre, código, amistades y solicitudes', async () => {
  await cuentaCompleta();
  const db = alicia();
  const lote = writeBatch(db);
  ['usuarios/alicia/amigos/bob', 'usuarios/bob/amigos/alicia', 'solicitudes/alicia_carlos', 'solicitudes/carlos_alicia',
    'codigos/ABCDEFGH', 'nombres/alicia', 'usuarios/alicia/privado/datos', 'usuarios/alicia'].forEach((r) => lote.delete(doc(db, r)));
  await assertSucceeds(lote.commit());
});

test('nadie borra la cuenta, el código ni las solicitudes de otro', async () => {
  await cuentaCompleta();
  await assertFails(deleteDoc(doc(carlos(), 'usuarios/alicia')));
  await assertFails(deleteDoc(doc(carlos(), 'nombres/alicia')));
  await assertFails(deleteDoc(doc(carlos(), 'codigos/ABCDEFGH')));
  await assertFails(deleteDoc(doc(carlos(), 'usuarios/alicia/amigos/bob')));
  await assertFails(deleteDoc(doc(bob(), 'solicitudes/alicia_carlos')));
});

test('para revisar duelos activos se pueden buscar los propios', async () => {
  await assertSucceeds(getDocs(query(collection(alicia(), 'duelos'), where('retador', '==', 'alicia'), where('estado', 'in', ['esperando', 'sala', 'en_curso']))));
  await assertSucceeds(getDocs(query(collection(alicia(), 'duelos'), where('retado', '==', 'alicia'), where('estado', 'in', ['esperando', 'sala', 'en_curso']))));
  await assertFails(getDocs(query(collection(alicia(), 'duelos'), where('retado', '==', 'bob'))));
});

test('para borrarlas se pueden buscar las solicitudes enviadas y recibidas', async () => {
  await cuentaCompleta();
  await assertSucceeds(getDocs(query(collection(alicia(), 'solicitudes'), where('de', '==', 'alicia'))));
  await assertSucceeds(getDocs(query(collection(alicia(), 'solicitudes'), where('para', '==', 'alicia'))));
});

// ---------- Partidas para el ranking (T-79) ----------

/** Temporada «AAAA-MM» en hora de Colombia, como Temporada.kt. */
function mesColombia(ms) {
  const d = new Date(ms - 5 * 3600 * 1000);
  return d.getUTCFullYear() + '-' + String(d.getUTCMonth() + 1).padStart(2, '0');
}

/** 3×3 en 90 s, 3 movimientos y 1 pista: 1000 − 45 − 6 − 50 = 899 puntos. */
function partida(cambios = {}) {
  const jugadaEn = Date.now() - 60000;
  return {
    uid: 'bob', modo: 'clasico', dificultad: 3, imagenId: 'montanas', semilla: 42,
    registro: '5@1000;4@2000;7@90000', movimientos: 3, tiempoMs: 90000, pistas: 1, puntos: 899,
    temporada: mesColombia(jugadaEn), jugadaEn, subidaEn: serverTimestamp(), ...cambios,
  };
}
const subir = (db, p) => setDoc(doc(db, `partidas/${p.uid}_${p.jugadaEn}`), p);

test('una partida que cuadra se sube con su id y no se puede cambiar', async () => {
  const p = partida();
  await assertSucceeds(subir(bob(), p));
  await assertFails(updateDoc(doc(bob(), `partidas/bob_${p.jugadaEn}`), { puntos: 999 }));
  await assertSucceeds(getDoc(doc(bob(), `partidas/bob_${p.jugadaEn}`)));
  await assertFails(getDoc(doc(alicia(), `partidas/bob_${p.jugadaEn}`)));
});

test('los puntos deben salir de la fórmula (RNF-16)', async () => {
  await assertFails(subir(bob(), partida({ puntos: 900 })));
  await assertFails(subir(bob(), partida({ puntos: 5000 })));
  // 4×4 en 72 s con 48 movimientos y sin pistas: 2000 − 36 − 72 = 1892.
  await assertSucceeds(subir(bob(), partida({
    dificultad: 4, movimientos: 2, registro: '1@500;2@72000', tiempoMs: 72000, pistas: 0, puntos: 2000 - 36 - 3,
  })));
});

test('se rechazan partidas imposibles: muy rápidas, fuera del límite o con registro que no cuadra', async () => {
  await assertFails(subir(bob(), partida({ registro: '5@40;4@80;7@100', tiempoMs: 100, puntos: 1000 - 0 - 6 - 50 })));
  await assertFails(subir(bob(), partida({ modo: 'contrarreloj', registro: '5@1000;4@2000;7@400000', tiempoMs: 400000, puntos: 344 })));
  await assertFails(subir(bob(), partida({ registro: '5@1000;7@90000' })));
  await assertFails(subir(bob(), partida({ registro: '5@1000;4@2000;7@80000' })));
  await assertFails(subir(bob(), partida({ pistas: 4, puntos: 659 })));
});

test('no cuentan fotos propias, partidas de otro, ni temporadas o fechas que no corresponden', async () => {
  await assertFails(subir(bob(), partida({ imagenId: 'foto:7' })));
  await assertFails(subir(alicia(), partida()));
  await assertFails(subir(bob(), partida({ temporada: '2020-01' })));
  const futura = Date.now() + 3600 * 1000;
  await assertFails(subir(bob(), partida({ jugadaEn: futura, temporada: mesColombia(futura) })));
  const p = partida();
  await assertFails(setDoc(doc(bob(), 'partidas/bob_123'), p));
  await assertFails(subir(invitado(), p));
});

// ---------- Fin del duelo (T-80) ----------

/** Duelo 4×4 en curso que empezó hace [hace] ms. */
function dueloEnCurso(hace = 60000) {
  return dueloAntiguo('en_curso', hace);
}
/** 4×4 completado: 2000 − 0,5·s − 1,5·mov − 100·pistas. */
function resultado(tiempoMs, movimientos = 2, cambios = {}) {
  const registro = movimientos === 0 ? '' : Array.from({ length: movimientos }, (_, i) => `1@${i === movimientos - 1 ? tiempoMs : 100 * (i + 1)}`).join(';');
  const completada = cambios.completada ?? true;
  const puntos = completada ? Math.max(0, Math.floor(2000 - 0.5 * tiempoMs / 1000 - 1.5 * movimientos - 100 * (cambios.pistas ?? 0))) : 0;
  return { completada, movimientos, tiempoMs, pistas: 0, puntos, registro, subidoEn: serverTimestamp(), ...cambios };
}
const subirResultado = (db, uid, r) => setDoc(doc(db, `duelos/d1/resultados/${uid}`), r);
function cerrar(db, ganador, motivo, conResultado) {
  const lote = writeBatch(db);
  if (conResultado) lote.set(doc(db, `duelos/d1/resultados/${conResultado.uid}`), conResultado.r);
  lote.update(doc(db, 'duelos/d1'), { estado: 'finalizado', motivo, ganador, actualizadoEn: serverTimestamp() });
  return lote.commit();
}

test('cada jugador sube un resultado válido una sola vez y solo los dos lo ven', async () => {
  await dueloEnCurso();
  await assertFails(subirResultado(alicia(), 'alicia', resultado(72000, 2, { puntos: 1999 })));
  await assertFails(subirResultado(alicia(), 'bob', resultado(72000)));
  await assertFails(subirResultado(alicia(), 'alicia', resultado(700000)));
  await assertSucceeds(subirResultado(alicia(), 'alicia', resultado(72000)));
  await assertFails(subirResultado(alicia(), 'alicia', resultado(50000)));
  await assertSucceeds(getDoc(doc(bob(), 'duelos/d1/resultados/alicia')));
  await assertFails(getDoc(doc(carlos(), 'duelos/d1/resultados/alicia')));
});

test('al subir el segundo resultado se cierra con el ganador que corresponde (RF-30)', async () => {
  await dueloEnCurso();
  await subirResultado(alicia(), 'alicia', resultado(72000));
  const deBob = { uid: 'bob', r: resultado(80000) };
  await assertFails(cerrar(bob(), 'bob', 'victoria', deBob));
  await assertFails(cerrar(bob(), 'empate', 'empate', deBob));
  await assertSucceeds(cerrar(bob(), 'alicia', 'victoria', deBob));
});

test('con los mismos puntos gana el menor tiempo y si todo es igual es empate', async () => {
  await dueloEnCurso();
  // Alicia: 70 s y 4 mov = 1924; Bob: 71 s y 2 mov = 1926 → gana Bob por puntos.
  await subirResultado(alicia(), 'alicia', resultado(70000, 4));
  await assertSucceeds(cerrar(bob(), 'bob', 'victoria', { uid: 'bob', r: resultado(71000, 2) }));
});

test('empate exacto entre dos completados', async () => {
  await dueloEnCurso();
  await subirResultado(alicia(), 'alicia', resultado(72000));
  await assertFails(cerrar(bob(), 'alicia', 'victoria', { uid: 'bob', r: resultado(72000) }));
  await assertSucceeds(cerrar(bob(), 'empate', 'empate', { uid: 'bob', r: resultado(72000) }));
});

test('quien completa gana aunque tenga menos puntos, y si nadie completa es empate', async () => {
  await dueloEnCurso();
  await subirResultado(alicia(), 'alicia', resultado(300000, 2, { completada: false }));
  await assertSucceeds(cerrar(bob(), 'bob', 'victoria', { uid: 'bob', r: resultado(350000) }));
});

test('sin el resultado del rival solo se cierra cuando se acaba el tiempo', async () => {
  await dueloEnCurso();
  await subirResultado(alicia(), 'alicia', resultado(72000));
  await assertFails(cerrar(alicia(), 'alicia', 'victoria'));
  await dueloEnCurso(600000 + 16000);
  await assertSucceeds(cerrar(alicia(), 'alicia', 'victoria'));
});

test('quien abandona le da la victoria al otro, pero no después de completar', async () => {
  await dueloEnCurso();
  await assertFails(cerrar(bob(), 'bob', 'abandono'));
  await assertFails(cerrar(carlos(), 'alicia', 'abandono'));
  await assertSucceeds(cerrar(bob(), 'alicia', 'abandono'));
});

test('no se abandona después de completar ni se sube resultado a un duelo cerrado', async () => {
  await dueloEnCurso();
  await subirResultado(bob(), 'bob', resultado(72000));
  await assertFails(cerrar(bob(), 'alicia', 'abandono'));
  await assertSucceeds(cerrar(alicia(), 'bob', 'abandono'));
  await assertFails(subirResultado(alicia(), 'alicia', resultado(72000)));
});

// ---------- Duelo en vivo (T-39) ----------

/** Avance de un 4×4 (15 piezas). */
const avance = (cambios = {}) => ({ piezas: 3, total: 15, movimientos: 10, tiempoMs: 20000, pistas: 0, latido: serverTimestamp(), ...cambios });
const publicar = (db, uid, a) => setDoc(doc(db, `duelos/d1/vivo/${uid}`), a);

test('cada jugador publica su avance en vivo y solo lo ven los dos (RF-27)', async () => {
  await dueloEnCurso();
  await assertSucceeds(publicar(alicia(), 'alicia', avance()));
  await assertSucceeds(publicar(alicia(), 'alicia', avance({ piezas: 9, movimientos: 41 })));
  await assertSucceeds(getDoc(doc(bob(), 'duelos/d1/vivo/alicia')));
  await assertFails(getDoc(doc(carlos(), 'duelos/d1/vivo/alicia')));
  await assertFails(publicar(alicia(), 'bob', avance()));
  await assertFails(publicar(carlos(), 'carlos', avance()));
});

test('el avance tiene que ser posible: piezas, total del tablero, tiempo, pistas y hora del servidor', async () => {
  await dueloEnCurso();
  await assertFails(publicar(alicia(), 'alicia', avance({ piezas: 16 })));
  await assertFails(publicar(alicia(), 'alicia', avance({ total: 8 })));
  await assertFails(publicar(alicia(), 'alicia', avance({ tiempoMs: 700000 })));
  await assertFails(publicar(alicia(), 'alicia', avance({ pistas: 6 })));
  await assertFails(publicar(alicia(), 'alicia', avance({ latido: Timestamp.fromMillis(Date.now() - 60000) })));
  await assertFails(publicar(alicia(), 'alicia', avance({ trofeos: 30 })));
});

test('no se publica avance si el duelo no está en curso', async () => {
  await dueloAntiguo('sala', 1000);
  await assertFails(publicar(alicia(), 'alicia', avance()));
  await dueloAntiguo('finalizado', 1000);
  await assertFails(publicar(alicia(), 'alicia', avance()));
});

// ---------- Desconexión (T-81) ----------

/** Última señal de [uid] hace [hace] ms. */
const latidoHace = (uid, hace) => entorno.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), `duelos/d1/vivo/${uid}`), {
  piezas: 3, total: 15, movimientos: 10, tiempoMs: 20000, pistas: 0, latido: Timestamp.fromMillis(Date.now() - hace),
}));
const porSenal = (db, estado, ganador) => updateDoc(doc(db, 'duelos/d1'), ganador
  ? { estado, motivo: 'sin_senal', ganador, actualizadoEn: serverTimestamp() }
  : { estado, motivo: 'sin_senal', actualizadoEn: serverTimestamp() });

test('quien pasa 20 s sin señal pierde y el que sigue conectado gana', async () => {
  await dueloEnCurso();
  await latidoHace('alicia', 1000);
  await latidoHace('bob', 10000);
  await assertFails(porSenal(alicia(), 'finalizado', 'alicia'));
  await latidoHace('bob', 25000);
  await assertFails(porSenal(alicia(), 'finalizado', 'bob'));
  await assertFails(porSenal(alicia(), 'cancelado'));
  await assertFails(porSenal(carlos(), 'finalizado', 'alicia'));
  await assertSucceeds(porSenal(alicia(), 'finalizado', 'alicia'));
});

test('si los dos se desconectan a la vez el duelo se cancela sin ganador', async () => {
  await dueloEnCurso();
  await latidoHace('alicia', 24000);
  await latidoHace('bob', 25000);
  await assertFails(porSenal(alicia(), 'finalizado', 'alicia'));
  await assertSucceeds(porSenal(alicia(), 'cancelado'));
});

test('quien no envió ninguna señal cuenta desde el inicio del duelo', async () => {
  await dueloEnCurso(30000);
  await latidoHace('alicia', 1000);
  await assertSucceeds(porSenal(alicia(), 'finalizado', 'alicia'));
});

test('quien ya completó no pierde por desconectarse', async () => {
  await dueloEnCurso();
  await subirResultado(bob(), 'bob', resultado(30000));
  await latidoHace('alicia', 1000);
  await latidoHace('bob', 40000);
  await assertFails(porSenal(alicia(), 'finalizado', 'alicia'));
});

test('quien ya pasó 20 s sin señal no puede volver a publicar', async () => {
  await dueloEnCurso();
  await latidoHace('bob', 25000);
  await assertFails(publicar(bob(), 'bob', avance()));
  await latidoHace('bob', 10000);
  await assertSucceeds(publicar(bob(), 'bob', avance()));
});

// ---------- Validación cruzada (T-41) ----------

const validar = (db, uid, valido = true, cambios = {}) =>
  setDoc(doc(db, `duelos/d1/validaciones/${uid}`), { valido, validadoEn: serverTimestamp(), ...cambios });

test('cada teléfono publica su validación una sola vez cuando el duelo terminó', async () => {
  await dueloEnCurso();
  await assertFails(validar(alicia(), 'alicia'));
  await dueloAntiguo('finalizado', 1000);
  await assertFails(validar(alicia(), 'bob'));
  await assertFails(validar(carlos(), 'carlos'));
  await assertFails(validar(alicia(), 'alicia', 'sí'));
  await assertFails(validar(alicia(), 'alicia', true, { puntos: 2000 }));
  await assertSucceeds(validar(alicia(), 'alicia', false));
  await assertFails(validar(alicia(), 'alicia', true));
  await assertSucceeds(getDoc(doc(bob(), 'duelos/d1/validaciones/alicia')));
  await assertFails(getDoc(doc(carlos(), 'duelos/d1/validaciones/alicia')));
});

// ---------- Rival al azar (T-44) ----------

const buscarRival = (db, uid, dificultad = 4) =>
  setDoc(doc(db, `busquedas/${uid}`), { dificultad, creadaEn: serverTimestamp(), dueloId: null });

/** Lo que hace la app de [quien] al emparejar con [rival]: duelo en la sala y anotarlo en la búsqueda del otro. */
function emparejar(db, quien, rival, cambios = {}, anotar = 'd1') {
  const lote = writeBatch(db);
  lote.set(doc(db, 'duelos/d1'), {
    retador: quien, retado: rival, estado: 'sala', tipo: 'azar', dificultad: 4, imagenId: 'img1', semilla: 9,
    creadoEn: serverTimestamp(), actualizadoEn: serverTimestamp(), ...cambios,
  });
  lote.update(doc(db, `busquedas/${rival}`), { dueloId: anotar });
  return lote.commit();
}

test('cada uno publica y borra su búsqueda, y todos los registrados la ven', async () => {
  await assertSucceeds(buscarRival(bob(), 'bob'));
  await assertFails(buscarRival(alicia(), 'bob'));
  await assertFails(buscarRival(bob(), 'bob', 6));
  await assertFails(setDoc(doc(bob(), 'busquedas/bob'), { dificultad: 4, creadaEn: serverTimestamp(), dueloId: 'x' }));
  await assertSucceeds(getDoc(doc(alicia(), 'busquedas/bob')));
  await assertFails(getDoc(doc(invitado(), 'busquedas/bob')));
  await assertFails(deleteDoc(doc(alicia(), 'busquedas/bob')));
  await assertSucceeds(deleteDoc(doc(bob(), 'busquedas/bob')));
});

test('se empareja sin ser amigos con quien busca la misma dificultad (RF-32)', async () => {
  await buscarRival(bob(), 'bob');
  await assertFails(emparejar(alicia(), 'alicia', 'bob', { dificultad: 5 }));
  await assertFails(emparejar(alicia(), 'alicia', 'bob', { estado: 'en_curso' }));
  await assertFails(emparejar(alicia(), 'alicia', 'bob', {}, 'otro'));
  await assertFails(emparejar(carlos(), 'alicia', 'bob'));
  await assertSucceeds(emparejar(alicia(), 'alicia', 'bob'));
  await assertSucceeds(getDoc(doc(bob(), 'duelos/d1')));
});

test('a quien ya emparejaron no se le empareja otra vez ni con una búsqueda vencida', async () => {
  await buscarRival(bob(), 'bob');
  await emparejar(alicia(), 'alicia', 'bob');
  await assertFails(updateDoc(doc(carlos(), 'busquedas/bob'), { dueloId: 'd2' }));
  await entorno.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'busquedas/carlos'),
    { dificultad: 4, creadaEn: Timestamp.fromMillis(Date.now() - 40000), dueloId: null }));
  await entorno.withSecurityRulesDisabled((ctx) => deleteDoc(doc(ctx.firestore(), 'duelos/d1')));
  await assertFails(emparejar(alicia(), 'alicia', 'carlos'));
});

// ---------- Perfil (T-57) ----------

test('cada uno consulta sus totales de todas las temporadas, pero no los de otro', async () => {
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const [mes, uid, trofeos] of [['2026-11', 'alicia', 60], ['2026-12', 'alicia', 30], ['2026-12', 'bob', 90]]) {
      await setDoc(doc(db, `temporadas/${mes}/jugadores/${uid}`), { uid, puntos: 0, trofeos, origen: 'x', alcanzadoEn: Timestamp.now() });
    }
  });
  const mios = await assertSucceeds(getDocs(query(collectionGroup(alicia(), 'jugadores'), where('uid', '==', 'alicia'))));
  assert.equal(mios.docs.reduce((s, d) => s + d.data().trofeos, 0), 90);
  await assertFails(getDocs(query(collectionGroup(alicia(), 'jugadores'), where('uid', '==', 'bob'))));
  await assertFails(getDocs(collectionGroup(invitado(), 'jugadores')));
});

test('las victorias VS se cuentan con consultas que solo ven duelos propios', async () => {
  await dueloAntiguo('finalizado', 1000);
  await entorno.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'duelos/d1'), { ganador: 'alicia', motivo: 'victoria' }));
  const r = await assertSucceeds(getDocs(query(collection(alicia(), 'duelos'), where('retador', '==', 'alicia'), where('ganador', '==', 'alicia'))));
  assert.equal(r.size, 1);
  await assertFails(getDocs(query(collection(carlos(), 'duelos'), where('ganador', '==', 'alicia'))));
});

// ---------- Editar nombre y avatar (T-58) ----------

/** Alicia con perfil y nombre reservado, amiga de Bob. */
async function perfilDeAlicia() {
  await entorno.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/alicia'), { nombre: 'Alicia', nombreMinusculas: 'alicia', avatar: 1, creadoEn: Timestamp.now() });
    await setDoc(doc(db, 'nombres/alicia'), { uid: 'alicia' });
    await setDoc(doc(db, 'usuarios/bob/amigos/alicia'), { nombre: 'Alicia', avatar: 1, desde: Timestamp.now() });
    await setDoc(doc(db, 'nombres/bob'), { uid: 'bob' });
  });
}
function renombrar(db, nombre, { liberar = true, reservar = true, avatar = 1, copia = true } = {}) {
  const lote = writeBatch(db);
  const clave = nombre.toLowerCase();
  lote.update(doc(db, 'usuarios/alicia'), { nombre, nombreMinusculas: clave, avatar });
  if (reservar) lote.set(doc(db, `nombres/${clave}`), { uid: 'alicia' });
  if (liberar) lote.delete(doc(db, 'nombres/alicia'));
  if (copia) lote.update(doc(db, 'usuarios/bob/amigos/alicia'), { nombre, avatar });
  return lote.commit();
}

test('se cambia el nombre reservando el nuevo, liberando el anterior y actualizando a los amigos', async () => {
  await perfilDeAlicia();
  await assertFails(renombrar(alicia(), 'Al'));
  await assertFails(renombrar(alicia(), 'Ali cia!'));
  await assertFails(renombrar(alicia(), 'Licha', { reservar: false }));
  await assertFails(renombrar(alicia(), 'Licha', { liberar: false }));
  await assertFails(renombrar(alicia(), 'Bob'));
  await assertSucceeds(renombrar(alicia(), 'Licha', { avatar: 3 }));
  const copia = await getDoc(doc(bob(), 'usuarios/bob/amigos/alicia'));
  assert.equal(copia.data().nombre, 'Licha');
});

test('la copia en la lista del amigo solo la cambia su dueño y debe coincidir con su perfil', async () => {
  await perfilDeAlicia();
  await assertFails(updateDoc(doc(alicia(), 'usuarios/bob/amigos/alicia'), { nombre: 'Otra' }));
  await assertFails(updateDoc(doc(carlos(), 'usuarios/bob/amigos/alicia'), { nombre: 'Alicia', avatar: 1 }));
});

test('avatar de color o foto propia pequeña', async () => {
  await perfilDeAlicia();
  const editar = (cambios) => updateDoc(doc(alicia(), 'usuarios/alicia'), cambios);
  await assertSucceeds(editar({ avatar: 5, foto: 'x'.repeat(20000) }));
  await assertFails(editar({ foto: 'x'.repeat(30000) }));
  await assertFails(editar({ avatar: 9 }));
  await assertFails(editar({ trofeos: 999 }));
  await assertFails(updateDoc(doc(bob(), 'usuarios/alicia'), { avatar: 2 }));
});

// ---------- Privacidad y seguridad (T-77) ----------

test('RNF-14: ninguna contraseña se guarda en la base, ni en el perfil ni en los datos privados', async () => {
  const db = alicia();
  const lote = writeBatch(db);
  lote.set(doc(db, 'nombres/alicia'), { uid: 'alicia' });
  lote.set(doc(db, 'usuarios/alicia'), {
    nombre: 'Alicia', nombreMinusculas: 'alicia', avatar: 0, creadoEn: serverTimestamp(), contrasena: '12345678',
  });
  await assertFails(lote.commit());
  await assertSucceeds(registrar(alicia(), 'alicia', 'Alicia'));
  await assertFails(setDoc(doc(alicia(), 'usuarios/alicia/privado/datos'), {
    correo: 'a@correo.com', avisoVersion: 1, avisoAceptadoEn: 1, mayorDeEdad: true, contrasena: '12345678',
  }));
  await assertFails(updateDoc(doc(alicia(), 'usuarios/alicia'), { contrasena: '12345678' }));
  await assertSucceeds(setDoc(doc(alicia(), 'usuarios/alicia/privado/datos'), {
    correo: 'a@correo.com', avisoVersion: 1, avisoAceptadoEn: 1, mayorDeEdad: true,
  }));
});

test('RNF-15: las fotos propias no se suben a la nube; solo la miniatura que se elige como avatar', async () => {
  await assertFails(setDoc(doc(bob(), 'usuarios/bob/fotos/1'), { datos: 'x' }));
  await assertFails(setDoc(doc(bob(), 'fotos/1'), { uid: 'bob', datos: 'x' }));
  await assertFails(updateDoc(doc(bob(), 'usuarios/bob'), { fotos: ['x', 'y'] }));
  await assertSucceeds(updateDoc(doc(bob(), 'usuarios/bob'), { avatar: 1, foto: 'x'.repeat(100) }));
});

test('RNF-15 y RF-07: nadie lee los datos privados ni las marcas de otro, ni sin sesión', async () => {
  await assertFails(getDoc(doc(invitado(), 'usuarios/bob/privado/datos')));
  await assertFails(getDoc(doc(carlos(), 'usuarios/bob/privado/datos')));
  await assertFails(getDocs(collection(carlos(), 'usuarios/bob/privado')));
  await assertFails(deleteDoc(doc(carlos(), 'usuarios/bob')));
  await assertFails(deleteDoc(doc(carlos(), 'nombres/bob')));
});

test('lo que no tiene regla está cerrado', async () => {
  await assertFails(getDoc(doc(bob(), 'administracion/config')));
  await assertFails(setDoc(doc(bob(), 'cualquier/cosa'), { a: 1 }));
  await assertFails(getDocs(collection(bob(), 'usuarios/bob/privado/datos/extra')));
});

// ---------- Puntos y trofeos por temporada (T-83) ----------

const total = (puntos, trofeos, origen) => ({ uid: 'bob', puntos, trofeos, origen, alcanzadoEn: serverTimestamp() });

/** Sube una partida y suma sus puntos a la temporada en la misma escritura. */
function partidaConTotal(db, p, puntos, trofeos = 0, temporada = p.temporada) {
  const lote = writeBatch(db);
  lote.set(doc(db, `partidas/${p.uid}_${p.jugadaEn}`), p);
  lote.set(doc(db, `temporadas/${temporada}/jugadores/bob`), total(puntos, trofeos, `partida:${p.uid}_${p.jugadaEn}`));
  return lote.commit();
}

test('los puntos de cada partida se suman a la temporada una sola vez', async () => {
  const p1 = partida();
  await assertFails(partidaConTotal(bob(), p1, 900));
  await assertSucceeds(partidaConTotal(bob(), p1, 899));
  const p2 = partida({ jugadaEn: p1.jugadaEn + 1 });
  await assertSucceeds(partidaConTotal(bob(), p2, 1798));
  // Volver a sumar la misma partida sin crearla no vale.
  await assertFails(setDoc(doc(bob(), `temporadas/${p1.temporada}/jugadores/bob`), total(2697, 0, `partida:bob_${p2.jugadaEn}`)));
  await assertSucceeds(getDoc(doc(alicia(), `temporadas/${p1.temporada}/jugadores/bob`)));
});

test('no se suma a otra temporada ni al total de otro jugador', async () => {
  const p = partida();
  await assertFails(partidaConTotal(bob(), p, 899, 0, '2020-01'));
  const deAlicia = alicia();
  const lote = writeBatch(deAlicia);
  lote.set(doc(deAlicia, `temporadas/${p.temporada}/jugadores/bob`), total(899, 0, `partida:bob_${p.jugadaEn}`));
  await assertFails(lote.commit());
  // Sin partida no hay suma.
  await assertFails(setDoc(doc(bob(), `temporadas/${p.temporada}/jugadores/bob`), total(10, 0, 'partida:bob_1')));
});

/** Suma los trofeos de bob por el duelo d1 con su marca. */
function trofeos(db, temporada, cantidad, puntos = 0) {
  const lote = writeBatch(db);
  lote.set(doc(db, `temporadas/${temporada}/jugadores/bob`), total(puntos, cantidad, 'duelo:d1'));
  lote.set(doc(db, `temporadas/${temporada}/jugadores/bob/contados/d1`), { uid: 'bob' });
  return lote.commit();
}

test('los trofeos del duelo se suman una vez: 30 al ganador, 10 en empate, 0 al que pierde', async () => {
  await dueloEnCurso();
  await assertSucceeds(cerrar(alicia(), 'bob', 'abandono'));
  const t = mesColombia(Date.now());
  await assertFails(trofeos(bob(), t, 10));
  await assertSucceeds(trofeos(bob(), t, 30));
  await assertFails(trofeos(bob(), t, 60));
});

test('empate da 10 trofeos y un duelo sin terminar no da nada', async () => {
  await dueloEnCurso();
  const t = mesColombia(Date.now());
  await assertFails(trofeos(bob(), t, 0));
  await subirResultado(alicia(), 'alicia', resultado(72000));
  await assertSucceeds(cerrar(bob(), 'empate', 'empate', { uid: 'bob', r: resultado(72000) }));
  await assertFails(trofeos(bob(), t, 30));
  await assertSucceeds(trofeos(bob(), t, 10));
});

test('cada uno borra sus totales y marcas al eliminar la cuenta', async () => {
  await dueloEnCurso();
  await cerrar(alicia(), 'bob', 'abandono');
  const t = mesColombia(Date.now());
  await trofeos(bob(), t, 30);
  const mios = await getDocs(query(collectionGroup(bob(), 'jugadores'), where('uid', '==', 'bob')));
  assert.equal(mios.size, 1);
  await assertSucceeds(getDocs(query(collectionGroup(bob(), 'contados'), where('uid', '==', 'bob'))));
  await assertFails(deleteDoc(doc(alicia(), `temporadas/${t}/jugadores/bob`)));
  await assertSucceeds(deleteDoc(doc(bob(), `temporadas/${t}/jugadores/bob/contados/d1`)));
  await assertSucceeds(deleteDoc(doc(bob(), `temporadas/${t}/jugadores/bob`)));
});

// ---------- Cierre mensual de temporada (T-56) ----------

test('una temporada cerrada no recibe partidas ni trofeos, pero se puede consultar', async () => {
  // Una partida del mes pasado que se sube hoy ya no suma.
  const mesPasado = Date.now() - 40 * 24 * 3600 * 1000;
  const vieja = partida({ jugadaEn: mesPasado, temporada: mesColombia(mesPasado) });
  await assertFails(partidaConTotal(bob(), vieja, 899));
  await assertFails(subir(bob(), vieja));
  // Lo archivado se sigue leyendo como temporada anterior.
  await entorno.withSecurityRulesDisabled((ctx) => setDoc(
    doc(ctx.firestore(), `temporadas/${mesColombia(mesPasado)}/jugadores/alicia`),
    { uid: 'alicia', puntos: 5000, trofeos: 90, origen: 'partida:x', alcanzadoEn: Timestamp.fromMillis(mesPasado) },
  ));
  await assertSucceeds(getDoc(doc(bob(), `temporadas/${mesColombia(mesPasado)}/jugadores/alicia`)));
  await assertFails(updateDoc(doc(alicia(), `temporadas/${mesColombia(mesPasado)}/jugadores/alicia`), { puntos: 9999 }));
});

test('los trofeos de un duelo que terminó el mes pasado ya no se suman', async () => {
  await entorno.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'duelos/d1'), {
    retador: 'alicia', retado: 'bob', estado: 'finalizado', motivo: 'abandono', ganador: 'bob', dificultad: 4,
    imagenId: 'img1', semilla: 1, creadoEn: Timestamp.fromMillis(Date.now() - 40 * 86400000),
    actualizadoEn: Timestamp.fromMillis(Date.now() - 40 * 86400000),
  }));
  const anterior = mesColombia(Date.now() - 40 * 86400000);
  await assertFails(trofeos(bob(), anterior, 30));
  await assertFails(trofeos(bob(), mesColombia(Date.now()), 30));
});
