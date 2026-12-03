import 'package:material_ui/material_ui.dart';

void main() => runApp(const SukaUangApp());

class SukaUangApp extends StatelessWidget {
  const SukaUangApp({super.key});

  @override
  Widget build(BuildContext context) {
    const mint = Color(0xFF99E5BA);
    const background = Color(0xFF101919);
    return MaterialApp(
      title: 'Suka Uang',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: mint,
          brightness: Brightness.dark,
        ),
        scaffoldBackgroundColor: background,
      ),
      home: const Scaffold(
        body: SafeArea(
          child: Padding(
            padding: EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Suka Uang',
                  style: TextStyle(
                    color: mint,
                    fontSize: 28,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                SizedBox(height: 12),
                Text(
                  'Versi iOS sedang dikembangkan.',
                  style: TextStyle(color: Color(0xFFA9C1B8), fontSize: 15),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
