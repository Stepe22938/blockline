//! The launcher's local Java-mod content port. Java bytecode is inspected, never executed.
use horizon_port_pack::check::{self, Verdict};
use jni::{JNIEnv, objects::{JClass, JString}, sys::jstring};
use std::{fs, io::{self, Write}, path::{Path, PathBuf}};

#[unsafe(no_mangle)]
extern "system" fn Java_io_github_juanluci_starling_LauncherHome_convertJar(
    mut env: JNIEnv,
    _class: JClass,
    source: JString,
    work: JString,
) -> jstring {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| -> Result<String, String> {
        let source = PathBuf::from(String::from(env.get_string(&source).map_err(|e| e.to_string())?));
        let work = PathBuf::from(String::from(env.get_string(&work).map_err(|e| e.to_string())?));
        let check = check::check(&source, &work.join("check"))?;
        if check.verdict == Verdict::No {
            return Err(check.summary);
        }
        let carry = work.join("check/carry");
        let package = work.join(format!("{}.hmod", check.mod_id));
        pack(&carry, &package)?;
        let parsed = horizon_mod_package::Package::read(&package).map_err(|e| e.to_string())?;
        horizon_mod_package::Content::read(&package, &parsed.manifest).map_err(|e| e.to_string())?;
        serde_json::to_string(&serde_json::json!({
            "file": package.to_string_lossy(),
            "id": check.mod_id,
            "name": check.name,
            "verdict": check.verdict.label(),
            "summary": check.summary,
            "ports": check.ports,
            "skipped": check.skipped,
        })).map_err(|e| e.to_string())
    }))
    .unwrap_or_else(|_| Err("Mod converter failed".into()));
    match result {
        Ok(json) => env.new_string(json).map_or(std::ptr::null_mut(), |s| s.into_raw()),
        Err(error) => {
            let _ = env.throw_new("java/io/IOException", error);
            std::ptr::null_mut()
        }
    }
}

fn pack(root: &Path, target: &Path) -> Result<(), String> {
    let part = target.with_extension("hmod.part");
    let result = (|| -> Result<(), String> {
        let file = fs::File::create(&part).map_err(|e| e.to_string())?;
        let mut zip = zip::ZipWriter::new(file);
        add(&mut zip, root, root).map_err(|e| e.to_string())?;
        zip.finish().map_err(|e| e.to_string())?;
        fs::rename(&part, target).map_err(|e| e.to_string())?;
        Ok(())
    })();
    if result.is_err() { let _ = fs::remove_file(&part); }
    result
}

fn add(zip: &mut zip::ZipWriter<fs::File>, root: &Path, directory: &Path) -> io::Result<()> {
    for entry in fs::read_dir(directory)? {
        let entry = entry?;
        let path = entry.path();
        let kind = fs::symlink_metadata(&path)?.file_type();
        if kind.is_symlink() { continue; }
        if kind.is_dir() {
            add(zip, root, &path)?;
        } else if kind.is_file() {
            let name = path.strip_prefix(root).map_err(io::Error::other)?
                .to_string_lossy().replace('\\', "/");
            zip.start_file(name, zip::write::SimpleFileOptions::default()
                .compression_method(zip::CompressionMethod::Deflated)).map_err(io::Error::other)?;
            io::copy(&mut fs::File::open(&path)?, zip)?;
            zip.flush()?;
        }
    }
    Ok(())
}
