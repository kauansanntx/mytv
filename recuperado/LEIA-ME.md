# Recuperação do app

- `FreeMyTV-2.0-base.apk`: o app copiado da Android TV em 13/12/2026, sem alterações.
  SHA-256: `f1bf10c2508c9b7e7118c7db4a37808b21d68fe4a2bc5e7251a5fdfb4939b5f2`
- Base do código: [simbasjungles/free-my-tv](https://github.com/simbasjungles/free-my-tv), versão 2.0.0, licença MIT (veja `LICENSE`).
- As personalizações foram reconstruídas a partir do APK e aplicadas sobre o código original. O APK gerado foi
  comparado com o da TV (código decompilado e recursos), mas ainda não foi testado em uma TV.
- Compile com `./build.sh --generic` e Java 17: o d8 do build-tools 34 falha com classes geradas pelo Java 21.
- A chave de assinatura (`freemytv.keystore`) não fica neste repositório. Guarde uma cópia dela em lugar seguro.
