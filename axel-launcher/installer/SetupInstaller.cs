using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using System.Windows.Forms;

[assembly: AssemblyTitle("AXEL 2.0.0 Launcher Setup")]
[assembly: AssemblyDescription("Установщик лаунчера AXEL 2.0.0 • При поддержке Bust MC")]
[assembly: AssemblyCompany("AXEL • Bust MC")]
[assembly: AssemblyProduct("AXEL Launcher")]
[assembly: AssemblyVersion("2.0.0.0")]

namespace AxelSetup
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new SetupForm());
        }
    }

    public class SetupForm : Form
    {
        private readonly string installDir;
        private readonly Label statusLabel;
        private readonly ProgressBar bar;
        private readonly Button installBtn;
        private readonly CheckBox launchCheck;
        private readonly CheckBox desktopCheck;
        private readonly TextBox pathBox;
        private bool installing = false;

        public SetupForm()
        {
            installDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "Programs", "AXEL-Launcher");

            Text = "Установка AXEL Launcher 2.0.0";
            Size = new Size(540, 360);
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = false;
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = Color.FromArgb(13, 18, 21);
            ForeColor = Color.FromArgb(242, 246, 243);
            Font = new Font("Segoe UI", 9.5f);

            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }

            var title = new Label
            {
                Text = "AXEL 2.0.0 LAUNCHER",
                Font = new Font("Segoe UI", 20f, FontStyle.Bold),
                ForeColor = Color.FromArgb(199, 239, 112),
                Location = new Point(28, 24),
                AutoSize = true
            };

            var sub = new Label
            {
                Text = "❄ Зимний сезон • Minecraft 1.21.1 • NeoForge 21.1.268 • При поддержке Bust MC",
                Font = new Font("Segoe UI", 9.2f, FontStyle.Bold),
                ForeColor = Color.FromArgb(172, 218, 242),
                Location = new Point(30, 62),
                AutoSize = true
            };

            var info = new Label
            {
                Text = "Устанавливает полный лаунчер вместе со встроенной Java 21, шейдером Sildur's Vibrant Lite и Axel 2.0.0.mrpack. Ошибка отсутствия AXEL-Launcher.cfg больше не появится!",
                ForeColor = Color.FromArgb(165, 184, 189),
                Location = new Point(30, 92),
                Size = new Size(468, 42)
            };

            var pathLbl = new Label
            {
                Text = "Папка установки (права администратора не требуются):",
                ForeColor = Color.FromArgb(208, 222, 219),
                Location = new Point(30, 146),
                AutoSize = true
            };

            pathBox = new TextBox
            {
                Text = installDir,
                Location = new Point(30, 168),
                Size = new Size(466, 26),
                BackColor = Color.FromArgb(20, 27, 31),
                ForeColor = Color.White,
                BorderStyle = BorderStyle.FixedSingle
            };

            desktopCheck = new CheckBox
            {
                Text = "Создать ярлык на рабочем столе и в меню «Пуск»",
                Checked = true,
                Location = new Point(30, 204),
                AutoSize = true,
                ForeColor = Color.FromArgb(215, 228, 224)
            };

            launchCheck = new CheckBox
            {
                Text = "Запустить AXEL Launcher сразу после установки",
                Checked = true,
                Location = new Point(30, 228),
                AutoSize = true,
                ForeColor = Color.FromArgb(215, 228, 224)
            };

            bar = new ProgressBar
            {
                Location = new Point(30, 262),
                Size = new Size(340, 22),
                Style = ProgressBarStyle.Continuous,
                Visible = false
            };

            statusLabel = new Label
            {
                Text = "Готово к установке (~98 МБ на диске)",
                ForeColor = Color.FromArgb(145, 170, 175),
                Location = new Point(30, 288),
                Size = new Size(340, 22)
            };

            installBtn = new Button
            {
                Text = "Установить",
                Location = new Point(382, 258),
                Size = new Size(116, 38),
                FlatStyle = FlatStyle.Flat,
                BackColor = Color.FromArgb(199, 239, 112),
                ForeColor = Color.FromArgb(18, 26, 12),
                Font = new Font("Segoe UI", 10f, FontStyle.Bold),
                Cursor = Cursors.Hand
            };
            installBtn.FlatAppearance.BorderSize = 0;
            installBtn.Click += async (s, e) => await RunInstall();

            Controls.AddRange(new Control[] {
                title, sub, info, pathLbl, pathBox, desktopCheck, launchCheck, bar, statusLabel, installBtn
            });
        }

        private async Task RunInstall()
        {
            if (installing) return;
            installing = true;
            installBtn.Enabled = false;
            pathBox.Enabled = false;
            bar.Visible = true;
            bar.Value = 0;

            string targetDir = pathBox.Text.Trim();
            if (string.IsNullOrEmpty(targetDir)) targetDir = installDir;

            try
            {
                statusLabel.Text = "Закрываем старый экземпляр...";
                foreach (var p in Process.GetProcessesByName("AXEL-Launcher"))
                {
                    try { p.Kill(); p.WaitForExit(1500); } catch { }
                }

                await Task.Run(() =>
                {
                    // Clean old app/runtime folders safely
                    string oldApp = Path.Combine(targetDir, "app");
                    string oldRt = Path.Combine(targetDir, "runtime");
                    if (Directory.Exists(oldApp)) Directory.Delete(oldApp, true);
                    if (Directory.Exists(oldRt)) Directory.Delete(oldRt, true);
                    Directory.CreateDirectory(targetDir);

                    using (Stream payload = Assembly.GetExecutingAssembly().GetManifestResourceStream("payload.zip"))
                    {
                        if (payload == null) throw new Exception("Встроенный архив payload.zip не найден.");
                        using (var zip = new ZipArchive(payload, ZipArchiveMode.Read))
                        {
                            int total = zip.Entries.Count;
                            int done = 0;
                            string normBase = Path.GetFullPath(targetDir).TrimEnd(Path.DirectorySeparatorChar) + Path.DirectorySeparatorChar;

                            foreach (var entry in zip.Entries)
                            {
                                string rel = entry.FullName;
                                // Strip top-level "AXEL-Launcher/" prefix if present
                                if (rel.StartsWith("AXEL-Launcher/", StringComparison.OrdinalIgnoreCase))
                                    rel = rel.Substring("AXEL-Launcher/".Length);
                                else if (rel.StartsWith("AXEL-Launcher\\", StringComparison.OrdinalIgnoreCase))
                                    rel = rel.Substring("AXEL-Launcher\\".Length);

                                if (string.IsNullOrEmpty(rel)) { done++; continue; }

                                string destPath = Path.GetFullPath(Path.Combine(targetDir, rel.Replace('/', Path.DirectorySeparatorChar)));
                                if (!destPath.StartsWith(normBase, StringComparison.OrdinalIgnoreCase)) { done++; continue; }

                                if (entry.FullName.EndsWith("/") || entry.FullName.EndsWith("\\"))
                                {
                                    Directory.CreateDirectory(destPath);
                                }
                                else
                                {
                                    Directory.CreateDirectory(Path.GetDirectoryName(destPath));
                                    using (var src = entry.Open())
                                    using (var dst = File.Create(destPath))
                                    {
                                        src.CopyTo(dst);
                                    }
                                }
                                done++;
                                if (done % 6 == 0 || done == total)
                                {
                                    int pct = Math.Min(100, (int)(done * 100.0 / Math.Max(1, total)));
                                    Invoke((Action)(() =>
                                    {
                                        bar.Value = pct;
                                        statusLabel.Text = string.Format("Распаковка файлов: {0} / {1} ({2}%)", done, total, pct);
                                    }));
                                }
                            }
                        }
                    }
                });

                string exePath = Path.Combine(targetDir, "AXEL-Launcher.exe");
                if (desktopCheck.Checked)
                {
                    statusLabel.Text = "Создаём ярлыки...";
                    CreateShortcut(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), "AXEL Launcher.lnk"), exePath, targetDir);
                    string startMenuDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.StartMenu), "Programs", "AXEL Launcher");
                    Directory.CreateDirectory(startMenuDir);
                    CreateShortcut(Path.Combine(startMenuDir, "AXEL Launcher.lnk"), exePath, targetDir);
                }

                bar.Value = 100;
                statusLabel.Text = "Готово! AXEL Launcher успешно установлен.";
                statusLabel.ForeColor = Color.FromArgb(199, 239, 112);

                if (launchCheck.Checked && File.Exists(exePath))
                {
                    Process.Start(new ProcessStartInfo(exePath) { WorkingDirectory = targetDir, UseShellExecute = true });
                    Close();
                }
                else
                {
                    installBtn.Text = "Готово";
                    installBtn.Enabled = true;
                    installBtn.Click += (s, e) => Close();
                }
            }
            catch (Exception ex)
            {
                MessageBox.Show("Ошибка установки: " + ex.Message, "AXEL Setup", MessageBoxButtons.OK, MessageBoxIcon.Error);
                statusLabel.Text = "Ошибка установки";
                statusLabel.ForeColor = Color.FromArgb(230, 106, 92);
                installBtn.Enabled = true;
                pathBox.Enabled = true;
                installing = false;
            }
        }

        private static void CreateShortcut(string linkPath, string targetPath, string workDir)
        {
            try
            {
                Type shellType = Type.GetTypeFromProgID("WScript.Shell");
                dynamic shell = Activator.CreateInstance(shellType);
                dynamic shortcut = shell.CreateShortcut(linkPath);
                shortcut.TargetPath = targetPath;
                shortcut.WorkingDirectory = workDir;
                shortcut.IconLocation = targetPath + ",0";
                shortcut.Description = "AXEL 2.0.0 Launcher • При поддержке Bust MC";
                shortcut.Save();
            }
            catch { }
        }
    }
}
