use jni::{objects::{JClass, JString}, sys::jstring, JNIEnv};

/// Recibe nombres separados por '\n' y devuelve los índices que coinciden, ordenados.
#[no_mangle]
pub extern "system" fn Java_com_nico_escritorio_MainActivity_filtrar<'a>(
    mut env: JNIEnv<'a>, _c: JClass<'a>, nombres: JString<'a>, texto: JString<'a>,
) -> jstring {
    let n: String = env.get_string(&nombres).map(Into::into).unwrap_or_default();
    let q: String = env.get_string(&texto).map(Into::into).unwrap_or_default();
    let q = q.to_lowercase();
    let mut v: Vec<(String, usize)> = n.split('\n').enumerate()
        .map(|(i, s)| (s.to_lowercase(), i))
        .filter(|(s, _)| s.contains(&q)).collect();
    v.sort();
    let r = v.iter().map(|x| x.1.to_string()).collect::<Vec<_>>().join(",");
    env.new_string(r).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}
