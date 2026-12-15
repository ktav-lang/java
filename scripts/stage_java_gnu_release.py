"""Сохранить проверенный GNU candidate в совместимых native release roles."""

import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys

SOURCE = 'b252ccfaed66505952ad63a99663e8b6ff530d62'
CANDIDATE_CORE = 'registry+https://github.com/rust-lang/crates.io-index'
TARGETS = {'x86_64-pc-windows-gnullvm': 'ktav_cabi-windows-amd64.dll', 'aarch64-pc-windows-gnullvm': 'ktav_cabi-windows-arm64.dll'}


def candidate_core_identity(evidence, expected_source_sha):
    # Analogous blocker guard: the 0.9.0 candidate is staged only with
    # the INDEPENDENTLY expected exact source SHA and the lock-verified
    # candidate core identity (no historical bytes, no invented values).
    source = json.loads((evidence / 'source-provenance.json').read_bytes())
    if source.get('source_ref') != expected_source_sha:
        raise ValueError('candidate staged from an unexpected source')
    if source.get('core_registry_source') != CANDIDATE_CORE:
        raise ValueError('candidate core registry provenance differs')
    try:
        core_lock = json.loads((evidence / 'core-provenance.json').read_bytes())
    except (ValueError, json.JSONDecodeError):
        raise ValueError('candidate core lock provenance missing or unreadable')
    if core_lock.get('source') != CANDIDATE_CORE or core_lock.get('checksum') != '5ed1219a040fa93ca1071085fd6660c94912fa911de7125ae01e2a1ca8f51257' or core_lock.get('version') != '0.9.0':
        raise ValueError('candidate core lock identity differs')
    if core_lock.get('lock_sha256') != hashlib.sha256((evidence / 'Cargo.lock').read_bytes()).hexdigest():
        raise ValueError('candidate staged against a different Cargo.lock')
    import tomllib
    lock = tomllib.loads((evidence / 'Cargo.lock').read_text())
    cores = [item for item in lock.get('package', []) if item['name'] == 'ktav']
    if len(cores) != 1 or cores[0].get('version') != '0.9.0' or cores[0].get('source') != CANDIDATE_CORE or cores[0].get('checksum') != '5ed1219a040fa93ca1071085fd6660c94912fa911de7125ae01e2a1ca8f51257':
        raise ValueError('candidate Cargo.lock core identity differs')


def stage(evidence, output, target, expected_source_sha=None):
    if target not in TARGETS or output.exists():
        raise ValueError('reviewed target and new release directory required')
    binary = evidence / 'ktav_cabi.dll'
    if binary.is_symlink() or not binary.is_file() or binary.stat().st_size > 128 * 1024 * 1024:
        raise ValueError('bounded regular candidate DLL required')
    report = json.loads(subprocess.check_output([sys.executable, '-I', str(Path(__file__).with_name('check_embedded_notices.py')), str(binary), str(evidence / 'NOTICE.json')]))
    runtime = json.loads((evidence / 'native-runtime-verification.json').read_bytes())
    source = json.loads((evidence / 'source-provenance.json').read_bytes())
    bundle = json.loads((evidence / 'NOTICE.json').read_bytes())
    candidate = expected_source_sha is not None and expected_source_sha != SOURCE
    if candidate:
        if expected_source_sha != source['source_ref']:
            raise ValueError('candidate staged from an unexpected source')
        candidate_core_identity(evidence, expected_source_sha)
    else:
        if source['source_ref'] != SOURCE:
            raise ValueError('source-bound GNU producer identity differs')
        if hashlib.sha256((evidence / 'Cargo.lock').read_bytes()).hexdigest() != 'a7066ecc92727ae12c3905cbf1a2b73266da609773356f725e931682381b7a8b':
            raise ValueError('reviewed SDK or original Java lock differs')
    if source['target'] != target or runtime['target'] != target or runtime['binary_sha256'] != report['binary_sha256']:
        raise ValueError('source-bound GNU producer identity differs')
    if source['sdk_archive_sha256'] != 'fd5462b7f5d93b2ff981fcd3f9c7e427e47f3203c64ea91c27bcc444eebd74cd':
        raise ValueError('reviewed SDK differs')
    compiler = bundle['rust_compiler_builtins']
    runtimes = bundle['non_cargo_runtimes']
    if compiler['profile_sha256'] != '39cbf18420d5e0c0a35fb2d5e5fbed4db755488ea0ca11414944ead9fbabab92' or len(compiler['materials']) != 14 or compiler['compiler_builtins_license'] != 'MIT AND Apache-2.0 WITH LLVM-exception':
        raise ValueError('complete reviewed compiler originals required')
    if len(runtimes) != 1 or runtimes[0]['target'] != target or runtimes[0]['catalog_sha256'] != '793c61f930c31a27f987c169eec4a07cc8c140dd16e91653fec3d029f803a816' or len(runtimes[0]['source_files']) != 58 or len(runtimes[0]['original_documents']) != 6:
        raise ValueError('complete reviewed runtime grants required')
    for item in compiler['materials']:
        raw = item['text'].encode('utf-8')
        if hashlib.sha256(raw).hexdigest() != item['sha256'] or len(raw) != item['bytes']:
            raise ValueError('delivered compiler original text differs')
    for item in runtimes[0]['original_documents']:
        if hashlib.sha256(item['text'].encode('utf-8')).hexdigest() != item['sha256']:
            raise ValueError('delivered runtime original text differs')
    output.mkdir(parents=True)
    asset = output / TARGETS[target]
    shutil.copyfile(binary, asset)
    shutil.copyfile(evidence / 'NOTICE.json', output / (asset.name + '.NOTICE.json'))
    manifest = {**report, 'binary': asset.name, 'source_ref': source['source_ref'], 'tooling_ref': source['tooling_ref'], 'target': target, 'sdk_archive_sha256': source['sdk_archive_sha256'], 'coverage': 'GNU native distribution role; original metadata hook only. Complete runtime and compiler grant texts remain embedded and in the adjacent NOTICE.json. No historical asset repair.'}
    (output / (asset.name + '.NOTICE.manifest.json')).write_text(json.dumps(manifest, sort_keys=True, indent=2) + '\n', encoding='utf-8')
    if asset.read_bytes() != binary.read_bytes():
        raise ValueError('staged release DLL differs')
    print(json.dumps(manifest, sort_keys=True))


if __name__ == '__main__':
    if len(sys.argv) not in (4, 6) or (len(sys.argv) == 6 and sys.argv[4] != '--expected-source'):
        raise SystemExit('usage: stage_java_gnu_release.py EVIDENCE NEW_OUTPUT TARGET [--expected-source SHA]')
    expected = sys.argv[5] if len(sys.argv) == 6 else None
    stage(Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3], expected)
