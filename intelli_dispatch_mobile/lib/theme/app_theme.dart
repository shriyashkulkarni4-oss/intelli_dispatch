import 'package:flutter/material.dart';

/// Sand & Espresso color tokens matching the React Tailwind theme.
class AppColors {
  AppColors._();

  // Light palette
  static const Color lightBgPage = Color(0xFFF4EFE7);
  static const Color lightBgSurface = Color(0xFFFFFCF7);
  static const Color lightBgSurfaceSecondary = Color(0xFFEEE6DB);
  static const Color lightBgSidebar = Color(0xFF352E29);
  static const Color lightTextPrimary = Color(0xFF352E29);
  static const Color lightTextSecondary = Color(0xFF74695E);
  static const Color lightAccentPrimary = Color(0xFF98724F);
  static const Color lightAccentHover = Color(0xFF805D3E);
  static const Color lightAccentSoft = Color(0xFFE9DDCD);
  static const Color lightBorder = Color(0xFFE5DCD0);
  static const Color lightBorderStrong = Color(0xFFC7B59D);

  // Dark palette
  static const Color darkBgPage = Color(0xFF211D1A);
  static const Color darkBgSurface = Color(0xFF2D2722);
  static const Color darkBgSurfaceSecondary = Color(0xFF393129);
  static const Color darkBgSidebar = Color(0xFF181512);
  static const Color darkTextPrimary = Color(0xFFF4EFE7);
  static const Color darkTextSecondary = Color(0xFFC1B4A5);
  static const Color darkAccentPrimary = Color(0xFFC3A17D);
  static const Color darkAccentHover = Color(0xFFD1B18E);
  static const Color darkAccentSoft = Color(0xFF3D332B);
  static const Color darkBorder = Color(0xFF4A4037);
  static const Color darkBorderStrong = Color(0xFF63564A);

  // Semantic status colors (Light)
  static const Color lightSuccessText = Color(0xFF47775C);
  static const Color lightSuccessBg = Color(0xFFE7F0E8);
  static const Color lightPendingText = Color(0xFF946A2D);
  static const Color lightPendingBg = Color(0xFFF5EBDD);
  static const Color lightProcessingText = Color(0xFF526C83);
  static const Color lightProcessingBg = Color(0xFFE8EEF3);
  static const Color lightFailedText = Color(0xFFA84D46);
  static const Color lightFailedBg = Color(0xFFF5E7E4);

  // Semantic status colors (Dark)
  static const Color darkSuccessText = Color(0xFF68A881);
  static const Color darkSuccessBg = Color(0xFF1F3025);
  static const Color darkPendingText = Color(0xFFDEAC66);
  static const Color darkPendingBg = Color(0xFF372A1B);
  static const Color darkProcessingText = Color(0xFF7E9FB9);
  static const Color darkProcessingBg = Color(0xFF1E2B37);
  static const Color darkFailedText = Color(0xFFDC7771);
  static const Color darkFailedBg = Color(0xFF39201E);
}

class SandPalette extends ThemeExtension<SandPalette> {
  final Color bgPage;
  final Color bgSurface;
  final Color bgSurfaceSecondary;
  final Color textPrimary;
  final Color textSecondary;
  final Color accent;
  final Color accentSoft;
  final Color border;
  final Color borderStrong;
  final Color successText;
  final Color successBg;
  final Color pendingText;
  final Color pendingBg;
  final Color processingText;
  final Color processingBg;
  final Color failedText;
  final Color failedBg;

  const SandPalette({
    required this.bgPage,
    required this.bgSurface,
    required this.bgSurfaceSecondary,
    required this.textPrimary,
    required this.textSecondary,
    required this.accent,
    required this.accentSoft,
    required this.border,
    required this.borderStrong,
    required this.successText,
    required this.successBg,
    required this.pendingText,
    required this.pendingBg,
    required this.processingText,
    required this.processingBg,
    required this.failedText,
    required this.failedBg,
  });

  static const light = SandPalette(
    bgPage: AppColors.lightBgPage,
    bgSurface: AppColors.lightBgSurface,
    bgSurfaceSecondary: AppColors.lightBgSurfaceSecondary,
    textPrimary: AppColors.lightTextPrimary,
    textSecondary: AppColors.lightTextSecondary,
    accent: AppColors.lightAccentPrimary,
    accentSoft: AppColors.lightAccentSoft,
    border: AppColors.lightBorder,
    borderStrong: AppColors.lightBorderStrong,
    successText: AppColors.lightSuccessText,
    successBg: AppColors.lightSuccessBg,
    pendingText: AppColors.lightPendingText,
    pendingBg: AppColors.lightPendingBg,
    processingText: AppColors.lightProcessingText,
    processingBg: AppColors.lightProcessingBg,
    failedText: AppColors.lightFailedText,
    failedBg: AppColors.lightFailedBg,
  );

  static const dark = SandPalette(
    bgPage: AppColors.darkBgPage,
    bgSurface: AppColors.darkBgSurface,
    bgSurfaceSecondary: AppColors.darkBgSurfaceSecondary,
    textPrimary: AppColors.darkTextPrimary,
    textSecondary: AppColors.darkTextSecondary,
    accent: AppColors.darkAccentPrimary,
    accentSoft: AppColors.darkAccentSoft,
    border: AppColors.darkBorder,
    borderStrong: AppColors.darkBorderStrong,
    successText: AppColors.darkSuccessText,
    successBg: AppColors.darkSuccessBg,
    pendingText: AppColors.darkPendingText,
    pendingBg: AppColors.darkPendingBg,
    processingText: AppColors.darkProcessingText,
    processingBg: AppColors.darkProcessingBg,
    failedText: AppColors.darkFailedText,
    failedBg: AppColors.darkFailedBg,
  );

  @override
  SandPalette copyWith({
    Color? bgPage,
    Color? bgSurface,
    Color? bgSurfaceSecondary,
    Color? textPrimary,
    Color? textSecondary,
    Color? accent,
    Color? accentSoft,
    Color? border,
    Color? borderStrong,
    Color? successText,
    Color? successBg,
    Color? pendingText,
    Color? pendingBg,
    Color? processingText,
    Color? processingBg,
    Color? failedText,
    Color? failedBg,
  }) {
    return SandPalette(
      bgPage: bgPage ?? this.bgPage,
      bgSurface: bgSurface ?? this.bgSurface,
      bgSurfaceSecondary: bgSurfaceSecondary ?? this.bgSurfaceSecondary,
      textPrimary: textPrimary ?? this.textPrimary,
      textSecondary: textSecondary ?? this.textSecondary,
      accent: accent ?? this.accent,
      accentSoft: accentSoft ?? this.accentSoft,
      border: border ?? this.border,
      borderStrong: borderStrong ?? this.borderStrong,
      successText: successText ?? this.successText,
      successBg: successBg ?? this.successBg,
      pendingText: pendingText ?? this.pendingText,
      pendingBg: pendingBg ?? this.pendingBg,
      processingText: processingText ?? this.processingText,
      processingBg: processingBg ?? this.processingBg,
      failedText: failedText ?? this.failedText,
      failedBg: failedBg ?? this.failedBg,
    );
  }

  @override
  SandPalette lerp(ThemeExtension<SandPalette>? other, double t) {
    if (other is! SandPalette) return this;
    return SandPalette(
      bgPage: Color.lerp(bgPage, other.bgPage, t)!,
      bgSurface: Color.lerp(bgSurface, other.bgSurface, t)!,
      bgSurfaceSecondary:
          Color.lerp(bgSurfaceSecondary, other.bgSurfaceSecondary, t)!,
      textPrimary: Color.lerp(textPrimary, other.textPrimary, t)!,
      textSecondary: Color.lerp(textSecondary, other.textSecondary, t)!,
      accent: Color.lerp(accent, other.accent, t)!,
      accentSoft: Color.lerp(accentSoft, other.accentSoft, t)!,
      border: Color.lerp(border, other.border, t)!,
      borderStrong: Color.lerp(borderStrong, other.borderStrong, t)!,
      successText: Color.lerp(successText, other.successText, t)!,
      successBg: Color.lerp(successBg, other.successBg, t)!,
      pendingText: Color.lerp(pendingText, other.pendingText, t)!,
      pendingBg: Color.lerp(pendingBg, other.pendingBg, t)!,
      processingText: Color.lerp(processingText, other.processingText, t)!,
      processingBg: Color.lerp(processingBg, other.processingBg, t)!,
      failedText: Color.lerp(failedText, other.failedText, t)!,
      failedBg: Color.lerp(failedBg, other.failedBg, t)!,
    );
  }
}

extension SandThemeContext on BuildContext {
  SandPalette get sand =>
      Theme.of(this).extension<SandPalette>() ?? SandPalette.light;
}

class AppTheme {
  AppTheme._();

  static ThemeData light() => _build(Brightness.light, SandPalette.light);
  static ThemeData dark() => _build(Brightness.dark, SandPalette.dark);

  static ThemeData _build(Brightness brightness, SandPalette p) {
    final isDark = brightness == Brightness.dark;
    return ThemeData(
      useMaterial3: true,
      brightness: brightness,
      scaffoldBackgroundColor: p.bgPage,
      colorScheme: ColorScheme(
        brightness: brightness,
        primary: p.accent,
        onPrimary: isDark ? const Color(0xFF1B1714) : Colors.white,
        secondary: p.bgSurfaceSecondary,
        onSecondary: p.textPrimary,
        error: p.failedText,
        onError: Colors.white,
        surface: p.bgSurface,
        onSurface: p.textPrimary,
      ),
      cardTheme: CardThemeData(
        color: p.bgSurface,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(14),
          side: BorderSide(color: p.border),
        ),
      ),
      appBarTheme: AppBarTheme(
        backgroundColor: p.bgSurface,
        foregroundColor: p.textPrimary,
        elevation: 0,
        scrolledUnderElevation: 0,
        surfaceTintColor: Colors.transparent,
      ),
      dividerColor: p.border,
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: p.bgSurfaceSecondary,
        contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: BorderSide(color: p.border),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: BorderSide(color: p.border),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: BorderSide(color: p.accent, width: 1.4),
        ),
        hintStyle: TextStyle(color: p.textSecondary, fontSize: 13),
        labelStyle: TextStyle(color: p.textSecondary, fontSize: 13),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: p.bgSurface,
        indicatorColor: p.accent.withValues(alpha: 0.18),
        labelTextStyle: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return TextStyle(
            fontSize: 10.5,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
            color: selected ? p.accent : p.textSecondary,
          );
        }),
        iconTheme: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return IconThemeData(
            size: 20,
            color: selected ? p.accent : p.textSecondary,
          );
        }),
      ),
      extensions: [p],
    );
  }
}
