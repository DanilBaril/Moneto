# Projeto Final — Moneto

Course: Desenvolvimento de Aplicações Móveis (DAM)
Student(s): Daniel Coelho — a51812
Date: 2026-06-16
Repository URL: https://github.com/DanilBaril/Moneto

---

## 1. Introduction

Moneto é uma app Android de gestão de finanças pessoais. O objetivo do projeto é cumprir os requisitos da disciplina: interação com um LLM, 3 a 5 main screens, sistema de amigos com informação pública/partilhada/privada, funcionamento offline e online, e arquitetura em Jetpack Compose com MVVM.

A ideia central é dar ao utilizador uma visão simples do seu orçamento mensal, das suas poupanças e dívidas, com a possibilidade de partilhar parte dessa informação com amigos e pedir dicas financeiras a uma IA.

## 2. System Overview

A app tem autenticação por email/password (Firebase Auth) e as seguintes áreas principais:

- **Fluxo** — ecrã principal com 3 subtabs: Orçamento (despesas por categoria vs. rendimento), Dicas (sugestões geradas pelo Gemini com base nos dados financeiros do utilizador) e Subscrições (gastos recorrentes mensais).
- **Poupanças** — objetivos de poupança com depósitos e cálculo automático de quanto é preciso poupar por mês até à deadline.
- **Dívidas** — dívidas a pagar e a receber, com pagamentos parciais, vista "por pessoa" (estilo Splitwise) e secção pessoal sem histórico associado.
- **Amigos** — lista de amigos, adicionar por email, perfil de cada amigo.
- **Perfil** — perfil próprio (editável) e perfil de amigos (respeitando a visibilidade dos campos).
- **Settings** — nome, moeda, rendimento mensal, despesas fixas por categoria, idioma (PT/EN), onboarding obrigatório após registo.

Casos de uso típicos: registar despesas e ver se está dentro do orçamento da categoria; criar um objetivo de poupança e acompanhar o progresso; registar uma dívida com um amigo e saldar pagamentos parciais; pedir dicas de poupança à IA; controlar o que os amigos podem ver do meu perfil.

## 3. Architecture and Design

Arquitetura MVVM com Jetpack Compose:

- `model/` — entidades (User, Expense, Subscription, Saving, Debt, Friendship), também usadas como entidades Room.
- `data/local/` — DAOs e `MonetoDatabase` (Room), para persistência offline.
- `data/` — repositórios (ExpenseRepository, SubscriptionRepository, SavingRepository, DebtRepository, UserRepository) que fazem a ponte entre Room (fonte de verdade local) e Firestore (sincronização online).
- `ui/screens/<feature>/` — cada feature tem o seu Screen (Composable) e ViewModel.
- `ui/navigation/` — `NavGraph` com as rotas (Screen, MainTab, FluxoTab, Settings).
- `ui/theme/` — cores e tema (light/dark).

Decisões principais:

- **Room como fonte de verdade local** com sincronização para Firestore, para garantir que a app funciona offline e sincroniza quando volta a haver rede.
- **Visibilidade por campo** (`User.visibility: Map<String, String>` com enum `Visibility { PUBLIC, SHARED, PRIVATE }`), editável nas Settings, em vez de um esquema fixo — dá ao utilizador controlo sobre cada campo do seu perfil.
- **Internacionalização via `stringResource`**, com idioma guardado em DataStore e aplicado por `attachBaseContext` na MainActivity.
- **Gemini API** para gerar dicas financeiras, com um limite mensal de gerações por utilizador para evitar abuso.

## 4. Implementation

Principais módulos:

- **Auth** (`ui/screens/auth/`) — login/registo com Firebase Auth; após registo, redireciona para Settings (onboarding) antes de entrar na app.
- **Fluxo** (`ui/screens/fluxo/`) — `FluxoViewModel` agrega despesas, subscrições e orçamento por categoria; `DicasViewModel` monta o prompt com o contexto financeiro do utilizador e chama a API do Gemini.
- **Poupanças** (`ui/screens/poupancas/`) — cálculo automático: `(targetAmount - depositosAtuais) / mesesAteDeadline`.
- **Dívidas** (`ui/screens/dividas/`) — pagamentos parciais, saldo líquido por pessoa (`DividasViewModel`).
- **Amigos / Perfil** (`ui/screens/friends/`, `ui/screens/profile/`) — pesquisa por email, visibilidade respeitada em `ProfileScreen` via `visibilityOf()`.
- **Settings** (`ui/screens/settings/`) — `SettingsViewModel` guarda nome, moeda, rendimento, despesas fixas (valores absolutos ou percentagem) e idioma.

Excerto da lógica de visibilidade (`User.kt`):

```kotlin
enum class Visibility { PUBLIC, SHARED, PRIVATE }

fun User.visibilityOf(field: String): Visibility =
    visibility[field]?.let { Visibility.valueOf(it) } ?: when (field) {
        "name", "email" -> Visibility.PUBLIC
        "currency" -> Visibility.SHARED
        else -> Visibility.PRIVATE
    }
```

## 5. Testing and Validation

A app foi testada manualmente em emulador e dispositivo físico, cobrindo: registo/login, onboarding, adicionar/editar/remover despesas, subscrições, poupanças e dívidas, troca de idioma, edição de visibilidade do perfil, e sistema de amigos.

Teste offline: criação de dados sem ligação à internet, confirmando que ficam guardados em Room e sincronizam para o Firestore quando a app volta a ter rede.

Validação de inputs: campos obrigatórios e valores numéricos positivos em todos os diálogos (despesas, dívidas, poupanças, subscrições, pagamentos, depósitos, settings), incluindo suporte a vírgula decimal do teclado PT.

Limitações conhecidas: não foi possível compilar o projeto no ambiente sandbox usado para parte do desenvolvimento assistido por IA (ver secção 13), pelo que a verificação de builds foi sempre feita no Android Studio local.

## 6. Usage Instructions

Requisitos: Android Studio, JDK 17, Android SDK (minSdk 26, compileSdk 35), conta Firebase própria.

1. Clonar o repositório.
2. Adicionar o `google-services.json` do projeto Firebase em `app/`.
3. Criar `local.properties` na raiz com `GEMINI_API_KEY=<a tua key>`.
4. Abrir o projeto no Android Studio e deixar o Gradle sincronizar (AGP 8.7.3, Kotlin 2.0.21).
5. Correr a app num emulador ou dispositivo físico com Android 8.0+ (API 26+).

---

# Autonomous Software Engineering Sections - only for [AC OK, AI OK] sections

## 7. Prompting Strategy

O desenvolvimento foi feito de forma incremental, com prompts diretos a descrever a feature ou bug a resolver (ex.: "adicionar vista por pessoa nas dívidas estilo Splitwise", "corrigir bug em que as expenses não são adicionadas"), em vez de um único prompt grande no início. Os prompts evoluíram de "criar a estrutura base" (modelo de dados, Room, repositórios) para pedidos cada vez mais específicos sobre UX e bugs reais encontrados em uso (ex.: vírgula decimal nos inputs, sincronização Firestore offline).

## 8. Autonomous Agent Workflow

O agente de IA foi usado para planear a estrutura do projeto (model, data, ui), implementar features completas (ecrã + ViewModel + repositório), corrigir bugs reportados após testes manuais, e escrever a internacionalização (PT/EN) de toda a app. O fluxo típico foi: descrever o pedido, o agente edita os ficheiros Kotlin/XML necessários, e a verificação final é feita a abrir e correr a app no Android Studio (o agente não conseguiu compilar Gradle no seu próprio ambiente, ver secção 13).

## 9. Verification of AI-Generated Artifacts

Toda a UI e lógica gerada foi verificada correndo a app no Android Studio (emulador/dispositivo físico), e por revisão manual do código gerado para confirmar que correspondia ao pedido. Bugs reportados após uso real (ex.: settings que não guardavam, expenses que não apareciam) foram investigados a ler o código (nunca via `cat`/`grep` no sandbox, que devolvia ficheiros corrompidos/truncados) e corrigidos um a um.

## 10. Human vs AI Contribution

Decisões de produto e requisitos (que features existem, como a visibilidade funciona, o que é o MVP) foram definidas pelo aluno. A IA foi usada para gerar a maior parte do código Kotlin/Compose a partir dessas decisões, e para sugerir e corrigir bugs concretos identificados em testes manuais feitos pelo aluno.

## 11. Ethical and Responsible Use

O principal risco identificado foi confiar em código gerado sem verificar o seu comportamento real (ex.: um bug de sincronização Firestore que parecia resolvido mas não estava, por causa de uma chamada `.await()` que nunca completa offline). Esse tipo de erro só foi detetado por teste manual real da app, não por leitura do código. Por isso, todas as features passaram por teste manual antes de serem consideradas concluídas.

---

# Development Process

## 12. Version Control and Commit History

O desenvolvimento foi feito sob controlo de versão com Git, com commits ao longo de várias sessões de trabalho (não apenas um commit final), refletindo a progressão por fases descritas em `FASES.txt` (modelo de dados e settings, lógica financeira, internacionalização, polish e correções de bugs).

## 13. Difficulties and Lessons Learned

A principal dificuldade técnica foi a impossibilidade de compilar o projeto (Compose + Room + Firebase) no ambiente sandbox usado para parte do trabalho assistido por IA: o passo `kspDebugKotlin` do Room nunca termina porque o sandbox mata o processo a cada 45 segundos, reiniciando sempre do zero. A solução foi confirmar sempre os builds no Android Studio local. Outra lição foi nunca confiar em `cat`/`grep` via shell nesse sandbox para verificar ficheiros grandes, que por vezes apareciam truncados — a leitura direta de ficheiros era sempre fiável. Por fim, alguns bugs (vírgula decimal, `await()` offline) só ficaram claros depois de testar a app a sério, não só de ler o código.

## 14. Future Improvements

Conversão automática de moedas via API externa (planeado na FASE 4 mas não concluído), visibilidade expandida do perfil a despesas/poupanças/dívidas, lista própria de "close friends", e mais testes automatizados (unitários e de instrumentação).

---

## 15. AI Usage Disclosure (Mandatory)

Foi usado um agente de IA (Claude, via Cowork) ao longo de várias sessões para gerar e editar código Kotlin/Compose, planear a arquitetura, corrigir bugs e escrever a internacionalização da app. O aluno manteve-se responsável por todas as decisões de produto, por testar manualmente cada feature e por verificar o código antes de o considerar concluído.
