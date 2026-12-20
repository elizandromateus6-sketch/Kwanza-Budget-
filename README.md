# Kwanza Budget

Aplicação pessoal de gestão financeira **offline** para Android, desenvolvida em **Kotlin**, **Jetpack Compose**, **Material 3**, **Room (SQLite)** e **DataStore**.

> **Nota sobre a plataforma:** Como este projeto foi criado no ambiente nativo Android (Kotlin/Compose), toda a arquitetura originalmente descrita para PWA (React + Dexie/IndexedDB + Recharts) foi implementada com equivalentes nativos superiores e sem servidor:
>
> | Conceito Web/PWA | Implementação Nativa Android |
> |---|---|
> | React + TypeScript + Tailwind | Kotlin + Jetpack Compose + Material 3 |
> | IndexedDB + Dexie.js | Room (SQLite local) + DataStore Preferences |
> | Recharts | Gráficos customizados em `Canvas` (evolução e rosca) |
> | Lucide React | Material Icons Rounded |
> | PWA / Cache offline | App Android nativa 100% offline (`allowBackup=false`, sem permissão de internet) |

---

## Estrutura de Pastas

```text
app/src/main/java/com/example/
├── KwanzaBudgetApp.kt                  # Singleton Room, Repository e DataStore
├── MainActivity.kt                     # Shell adaptativo (NavigationBar/NavigationRail), SAF export/import e PIN gate
├── data/
│   ├── local/
│   │   ├── entities/                   # AccountEntity, CategoryEntity, TransactionEntity
│   │   ├── dao/                        # AccountDao, CategoryDao, TransactionDao
│   │   ├── KwanzaDatabase.kt           # Base de dados SQLite local
│   │   └── InitialSeedData.kt          # Categorias iniciais e 3 contas vazias (0,00 Kz)
│   ├── preferences/
│   │   └── UserPreferencesStore.kt     # Tema, privacidade de saldo e hash/salt do PIN
│   └── repository/
│       └── FinanceRepository.kt        # Transações atómicas e validações
├── domain/
│   ├── model/FinanceModels.kt          # Enums, filtros e DTOs
│   ├── service/
│   │   ├── FinancialCalculator.kt      # Cálculos exatos em cêntimos (Long), saldos e transferências
│   │   ├── BackupExportService.kt      # Exportação CSV/JSON e restauro JSON
│   │   └── PinSecurityService.kt       # Hash SHA-256 com salt para bloqueio local
│   └── ai/
│       ├── AiAssistantContract.kt      # Interface modular para futura IA (sem chaves no cliente)
│       ├── FinancialAiContextBuilder.kt# Serializador JSON baseado apenas em dados reais
│       └── LocalInsightsEngine.kt      # Motor determinístico offline para perguntas frequentes
├── util/
│   ├── CurrencyFormatter.kt            # Formatação e parsing AOA/Kz
│   ├── DateUtils.kt                    # Formato DD/MM/AAAA e limites de período
│   └── IconCatalog.kt                  # Catálogo de ícones persistíveis
└── ui/
    ├── theme/                          # Paleta verde-esmeralda, branco, neutros e fontes locais
    ├── navigation/Routes.kt            # Rotas de navegação
    ├── viewmodel/FinanceViewModel.kt   # Estado reativo com StateFlow
    ├── components/                     # HeroBalanceCard, gráficos, formulário e ecrã de PIN
    └── screens/                        # Dashboard, Histórico, Contas, Relatórios, Categorias, Definições e Análise IA
```

---

## Precisão Financeira e Integridade

- Todos os valores monetários são armazenados como `Long` em **cêntimos** (1 Kz = 100 cêntimos), evitando erros de vírgula flutuante.
- **Transferências internas** debitam a conta de origem e creditam a conta de destino sem contabilizarem como entradas nem despesas.
- A coluna única `clientRequestId` (com `OnConflictStrategy.IGNORE`) impede registos duplicados por cliques repetidos.
- Nenhum dado fictício é pré-carregado no dashboard.

---

## Segurança e Privacidade

- **100% local:** zero chamadas de rede, zero rastreadores, zero anúncios.
- **Proteção por PIN:** utiliza hash `SHA-256` com salt aleatório. Conforme exigido, o PIN é **apenas um bloqueio de acesso à interface** e **não encripta** o ficheiro da base de dados SQLite.

---

## Executar e Testar

- Abrir o projeto no Android Studio ou compilar via Gradle:
  ```bash
  ./gradlew :app:assembleDebug
  ```
- Executar testes unitários dos cálculos financeiros, transferências, moeda e PIN:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```

## Cópia de Segurança e Restauro

1. Aceda a **Mais (Definições)** → **Guardar cópia de segurança (JSON)** ou **Relatórios → JSON**.
2. Guarde o ficheiro `.json` num local seguro (armazenamento local ou drive pessoal).
3. Para restaurar, aceda a **Mais (Definições)** → **Restaurar cópia de segurança (JSON)** e selecione o ficheiro.
4. Para análise em Excel/LibreOffice, use **Exportar histórico (CSV)**.

## Preparação para Futura IA

O pacote `domain/ai/` define a interface `FinancialAiAssistant` e o construtor `FinancialAiContextBuilder`. Para ligar um assistente real no futuro, implemente `FinancialAiAssistant` comunicando com um **proxy backend seguro** (nunca coloque chaves de API diretamente no código Android).
