# Gestes de l'île — NOVA ISLAND Pro V3.1

Référence des gestes, des états et des priorités. Vaut pour la version 3.1.0 (build 161 et
suivants). Les libellés entre parenthèses sont ceux affichés dans l'application.

## Gestes

| # | Geste | Résultat | Contexte |
|---|---|---|---|
| 1 | Appui court | Ouvre l'application à l'origine de l'activité | Toujours |
| 2 | Appui long | Ouvre la carte (outils de contrôle) | Toujours |
| 3 | Glisser vers le bas | La carte se déploie en suivant le doigt | Sur la barre ou la capsule |
| 4 | Glisser vers le haut | La carte se replie en barre | Carte ouverte |
| 5 | Glisser vers le haut | Ferme l'activité | Barre fermée |
| 6 | Glisser vers la gauche | Masque l'activité / activité suivante | Barre ou carte |
| 7 | Glisser vers la droite | Réaffiche / activité précédente | Barre ou carte |

### Règle à retenir

> Appuyer = ouvrir, appui long = déployer, glisser bas = agrandir, glisser haut = réduire ou
> fermer, gauche/droite = naviguer ou masquer.

## États

| État | Taille | Contenu | Sortie |
|---|---|---|---|
| Capsule | 26 × 20 dp | Icône seule, posée sur le poinçon | Notification, glisser bas |
| Barre | 240 × 30 dp | Icône, titre, valeur | Appui long, glisser bas |
| Carte | 371 × 170 dp | Contenu, actions, indicateur d'activités | Glisser haut, fermer |

## Priorité des activités

| Rang | Activité | Score |
|---|---|---|
| 1 | Appel | 5 |
| 2 | Minuteur | 4 |
| 3 | Navigation | 3 |
| 4 | Musique | 2 |
| 5 | Téléchargement | 1 |
| 6 | Message | 0 |

L'activité la plus haute s'affiche en premier, la plus récente d'abord à rang égal. Un glissement
horizontal passe d'une activité à l'autre.

## Boutons de la carte

| Bouton | Fonction |
|---|---|
| Ouvrir | Lance l'application (toujours présent) |
| Répondre | Réponse rapide sans quitter l'écran |
| Actions de l'application | Jusqu'à deux actions fournies par la notification |
| Croix | Ferme l'île |
| Points | Nombre d'activités en cours |

## Ce qui n'existe pas

- Pas de geste depuis le bord de l'écran.
- Pas de double appui.
- Le glissement horizontal change d'activité seulement s'il y en a plusieurs ; sinon il masque ou
  réaffiche la barre.

---

# إيماءات الجزيرة — NOVA ISLAND Pro V3.1

## الإيماءات

| # | الإيماءة | النتيجة | متى تعمل |
|---|---|---|---|
| ١ | نقرة قصيرة | يفتح التطبيق صاحب النشاط | دائماً |
| ٢ | ضغط مطوّل | تفتح البطاقة (أدوات التحكم) | دائماً |
| ٣ | سحب لأسفل | تتمدّد البطاقة مع الإصبع | على الشريط أو المصغّرة |
| ٤ | سحب لأعلى | تُصغّر البطاقة إلى شريط | والبطاقة مفتوحة |
| ٥ | سحب لأعلى | تُغلق النشاط | والشريط مغلق |
| ٦ | سحب يسار | تُخفى / النشاط التالي | شريط أو بطاقة |
| ٧ | سحب يمين | تُظهر / النشاط السابق | شريط أو بطاقة |

> **القاعدة:** نقرة = افتح · ضغطة مطوّلة = وسّع · لأسفل = كبّر · لأعلى = صغّر أو أغلق ·
> يمين/يسار = تنقّل أو أخفِ.

## الحالات

| الحالة | الحجم | ما تراه | كيف تخرج منها |
|---|---|---|---|
| مصغّرة | 26×20dp | أيقونة صغيرة على الثقب | وصول إشعار / سحب لأسفل |
| شريط | 240×30dp | أيقونة + عنوان + قيمة | ضغطة مطوّلة / سحب لأسفل |
| بطاقة | 371×170dp | المحتوى والأزرار ومؤشر الأنشطة | سحب لأعلى / إغلاق |

## الأولوية

| الرتبة | النشاط | النقاط |
|---|---|---|
| ١ | مكالمة | ٥ |
| ٢ | مؤقت | ٤ |
| ٣ | ملاحّة | ٣ |
| ٤ | موسيقى | ٢ |
| ٥ | تنزيل | ١ |
| ٦ | رسالة | ٠ |

الأعلى رتبةً يظهر أولاً، والأحدث أولاً داخل الرتبة نفسها. السحب الأفقي ينقلك بين الأنشطة.

## ما لا يعمل

- لا يوجد سحب من حافة الشاشة.
- لا يوجد نقر مزدوج.
- السحب الأفقي يبدّل الأنشطة فقط عند وجود أكثر من نشاط؛ وإلا فهو إخفاء/إظهار.
